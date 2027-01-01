package es.uma.garantia.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * Desbloqueo manual de cuentas por el Administrador (RF5).
 *
 * Como en GestionRolesService, además de la regla por ruta de SecurityConfig
 * el método comprueba el permiso con @PreAuthorize.
 */
@Service
public class GestionBloqueosService {

	private static final Logger log = LoggerFactory.getLogger(GestionBloqueosService.class);

	private final UsuarioRepository usuarios;

	public GestionBloqueosService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	/**
	 * Quita el bloqueo de la cuenta y pone a cero su contador de intentos fallidos.
	 * Desbloquear una cuenta que no está bloqueada no es un error: simplemente no cambia nada.
	 */
	@Transactional
	@PreAuthorize("hasAuthority('ROLES_GESTIONAR')")
	public Usuario desbloquear(Long usuarioId, String emailAdministrador) {
		Usuario usuario = usuarios.findById(usuarioId).orElseThrow(UsuarioNoEncontradoException::new);

		if (usuario.tieneIntentosFallidosOBloqueo()) {
			usuario.desbloquear();
			usuarios.save(usuario);
			log.info("Cuenta {} desbloqueada por {}", usuario.getEmail(), Usuario.normalizarEmail(emailAdministrador));
		}
		return usuario;
	}
}
