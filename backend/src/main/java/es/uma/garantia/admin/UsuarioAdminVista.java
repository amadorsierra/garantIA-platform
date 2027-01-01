package es.uma.garantia.admin;

import java.time.LocalDateTime;

import es.uma.garantia.seguridad.Rol;
import es.uma.garantia.usuario.Usuario;

/**
 * Cuenta tal como la ve el administrador.
 * "bloqueadaHasta" solo tiene valor mientras la cuenta está bloqueada por intentos fallidos.
 */
public record UsuarioAdminVista(Long id, String nombreUsuario, String email, Rol rol,
		boolean bloqueada, LocalDateTime bloqueadaHasta) {

	public static UsuarioAdminVista de(Usuario usuario) {
		boolean bloqueada = usuario.estaBloqueada(LocalDateTime.now());
		return new UsuarioAdminVista(usuario.getId(), usuario.getNombreUsuario(), usuario.getEmail(), usuario.getRol(),
				bloqueada, bloqueada ? usuario.getBloqueadaHasta() : null);
	}
}
