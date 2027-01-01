package es.uma.garantia.seguridad;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * Bloqueo de cuentas por intentos fallidos (patrón Account Lockout).
 *
 * Lo usa AutenticacionConBloqueo en cada petición con credenciales. Cada método lee la cuenta
 * con su fila bloqueada (SELECT ... FOR UPDATE), así que las peticiones simultáneas a la misma
 * cuenta se procesan de una en una y ningún intento fallido se pierde.
 */
@Service
public class BloqueoCuentasService {

	private final UsuarioRepository usuarios;
	private final RegistroEventosSeguridad eventos;
	private final PropiedadesBloqueo propiedades;
	private final Clock reloj;

	public BloqueoCuentasService(UsuarioRepository usuarios, RegistroEventosSeguridad eventos,
			PropiedadesBloqueo propiedades, Clock reloj) {
		this.usuarios = usuarios;
		this.eventos = eventos;
		this.propiedades = propiedades;
		this.reloj = reloj;
	}

	/**
	 * Las credenciales no son válidas (P1, P2).
	 *
	 * - Cuenta no bloqueada: suma un intento fallido y, al llegar al umbral, la bloquea.
	 * - Cuenta bloqueada: solo se registra el acceso rechazado. El intento no cuenta ni alarga
	 *   el bloqueo, para que un atacante no pueda mantener bloqueada una cuenta ajena (SC4, M3).
	 * - Correo que no existe: no hay cuenta que contar y no se guarda nada.
	 */
	@Transactional
	public void registrarIntentoFallido(String email) {
		Optional<Usuario> cuenta = usuarios.buscarParaActualizar(Usuario.normalizarEmail(email));
		if (cuenta.isEmpty()) {
			return;
		}

		Usuario usuario = cuenta.get();
		LocalDateTime ahora = LocalDateTime.now(reloj);
		if (usuario.estaBloqueada(ahora)) {
			eventos.registrar(TipoEventoSeguridad.ACCESO_RECHAZADO_BLOQUEO, usuario);
			return;
		}

		boolean seHaBloqueado = usuario.anotarIntentoFallido(ahora, propiedades.umbralIntentos(),
				propiedades.duracionBloqueo());
		usuarios.save(usuario);

		eventos.registrar(TipoEventoSeguridad.INTENTO_FALLIDO, usuario);
		if (seHaBloqueado) {
			eventos.registrar(TipoEventoSeguridad.BLOQUEO, usuario);
		}
	}

	/**
	 * Las credenciales son válidas. Decide si se permite el acceso.
	 *
	 * - Cuenta bloqueada: se rechaza aunque la contraseña sea correcta (P3) y no se toca el contador.
	 * - Cuenta no bloqueada: se permite y el contador de intentos fallidos vuelve a cero (P7).
	 *
	 * La comprobación se hace con la fila bloqueada: si otra petición acaba de bloquear la cuenta,
	 * esta la ve bloqueada y no la puede desbloquear con un acceso correcto.
	 *
	 * @return true si se permite el acceso
	 */
	@Transactional
	public boolean registrarAccesoCorrecto(String email) {
		Optional<Usuario> cuenta = usuarios.buscarParaActualizar(Usuario.normalizarEmail(email));
		if (cuenta.isEmpty()) {
			// La cuenta se ha borrado justo después de comprobar la contraseña
			return false;
		}

		Usuario usuario = cuenta.get();
		if (usuario.estaBloqueada(LocalDateTime.now(reloj))) {
			eventos.registrar(TipoEventoSeguridad.ACCESO_RECHAZADO_BLOQUEO, usuario);
			return false;
		}

		if (usuario.tieneIntentosFallidos()) {
			usuario.reiniciarBloqueo();
			usuarios.save(usuario);
		}
		return true;
	}
}
