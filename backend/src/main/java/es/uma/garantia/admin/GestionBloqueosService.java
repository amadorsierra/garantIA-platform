package es.uma.garantia.admin;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uma.garantia.seguridad.EventoSeguridad;
import es.uma.garantia.seguridad.EventoSeguridadRepository;
import es.uma.garantia.seguridad.RegistroEventosSeguridad;
import es.uma.garantia.seguridad.TipoEventoSeguridad;
import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * Gestión de las cuentas bloqueadas por el Administrador (bloqueo de cuentas, RF5).
 *
 * Como en GestionRolesService, además de la regla por ruta de SecurityConfig cada método
 * comprueba el permiso con @PreAuthorize: solo un Administrador puede desbloquear (P6, SC5).
 */
@Service
public class GestionBloqueosService {

	private final UsuarioRepository usuarios;
	private final EventoSeguridadRepository eventos;
	private final RegistroEventosSeguridad registroEventos;
	private final Clock reloj;

	public GestionBloqueosService(UsuarioRepository usuarios, EventoSeguridadRepository eventos,
			RegistroEventosSeguridad registroEventos, Clock reloj) {
		this.usuarios = usuarios;
		this.eventos = eventos;
		this.registroEventos = registroEventos;
		this.reloj = reloj;
	}

	/**
	 * Desbloquea la cuenta antes de que expire el bloqueo y pone el contador de intentos
	 * fallidos a cero (P6). Queda registrado quién lo ha hecho (P8).
	 *
	 * Si la cuenta no estaba bloqueada, solo se pone el contador a cero: la operación se puede
	 * repetir sin problema.
	 */
	@Transactional
	@PreAuthorize("hasAuthority('ROLES_GESTIONAR')")
	public EstadoBloqueoVista desbloquear(Long usuarioId, String emailAdministrador) {
		Usuario usuario = usuarios.findById(usuarioId).orElseThrow(UsuarioNoEncontradoException::new);

		usuario.reiniciarBloqueo();
		usuarios.save(usuario);
		registroEventos.registrar(TipoEventoSeguridad.DESBLOQUEO, usuario,
				Usuario.normalizarEmail(emailAdministrador));

		return EstadoBloqueoVista.de(usuario, LocalDateTime.now(reloj));
	}

	/** Cuentas bloqueadas en este momento. */
	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('ROLES_GESTIONAR')")
	public List<EstadoBloqueoVista> listarBloqueadas() {
		LocalDateTime ahora = LocalDateTime.now(reloj);
		List<EstadoBloqueoVista> resultado = new ArrayList<>();
		for (Usuario usuario : usuarios.findByBloqueadaHastaAfterOrderByEmail(ahora)) {
			resultado.add(EstadoBloqueoVista.de(usuario, ahora));
		}
		return resultado;
	}

	/** Registro de eventos de seguridad, del más reciente al más antiguo (P8). */
	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('AUDITORIA_CONSULTAR')")
	public List<EventoSeguridadVista> consultarEventos() {
		List<EventoSeguridadVista> resultado = new ArrayList<>();
		for (EventoSeguridad evento : eventos.findAllByOrderByFechaDescIdDesc()) {
			resultado.add(EventoSeguridadVista.de(evento));
		}
		return resultado;
	}
}
