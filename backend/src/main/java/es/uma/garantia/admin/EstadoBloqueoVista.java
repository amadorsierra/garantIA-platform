package es.uma.garantia.admin;

import java.time.LocalDateTime;

import es.uma.garantia.usuario.Usuario;

/**
 * Estado del bloqueo de una cuenta tal como lo ve el administrador.
 * "bloqueadaHasta" solo tiene valor mientras la cuenta está bloqueada.
 */
public record EstadoBloqueoVista(Long id, String nombreUsuario, String email, int intentosFallidos,
		boolean bloqueada, LocalDateTime bloqueadaHasta) {

	public static EstadoBloqueoVista de(Usuario usuario, LocalDateTime ahora) {
		boolean bloqueada = usuario.estaBloqueada(ahora);
		return new EstadoBloqueoVista(usuario.getId(), usuario.getNombreUsuario(), usuario.getEmail(),
				usuario.getIntentosFallidos(), bloqueada, bloqueada ? usuario.getBloqueadaHasta() : null);
	}
}
