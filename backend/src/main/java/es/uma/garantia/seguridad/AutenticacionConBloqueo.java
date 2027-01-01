package es.uma.garantia.seguridad;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Autenticación con correo y contraseña con bloqueo de cuentas (patrón Account Lockout).
 *
 * Como la API usa HTTP Basic sin sesión, cada petición con credenciales pasa por aquí
 * y cuenta como un intento de inicio de sesión.
 *
 * 1. Se comprueba la contraseña siempre, también con la cuenta bloqueada. Así las tres
 *    situaciones (contraseña incorrecta, correo inexistente y cuenta bloqueada) hacen el mismo
 *    trabajo con BCrypt y no se distinguen por el tiempo de respuesta. Para un correo que no existe,
 *    DaoAuthenticationProvider también calcula un BCrypt de relleno.
 * 2. Si es incorrecta, se anota el intento fallido (y se bloquea la cuenta al llegar al umbral).
 * 3. Si es correcta, solo se permite el acceso si la cuenta no está bloqueada (P3).
 *
 * Todos los rechazos lanzan la misma excepción con el mismo mensaje, y RespuestasSeguridad responde
 * a todos con el mismo 401 y el mismo cuerpo: no se revela si la cuenta existe ni si está bloqueada (P4).
 */
@Component
public class AutenticacionConBloqueo implements AuthenticationProvider {

	/** Mensaje interno de todos los rechazos. No llega al cliente, que siempre recibe el mismo 401. */
	static final String CREDENCIALES_NO_VALIDAS = "Credenciales no válidas";

	private final DaoAuthenticationProvider comprobacionCredenciales;
	private final BloqueoCuentasService bloqueos;

	public AutenticacionConBloqueo(UsuarioDetailsService usuarios, PasswordEncoder passwordEncoder,
			BloqueoCuentasService bloqueos) {
		this.comprobacionCredenciales = new DaoAuthenticationProvider(usuarios);
		this.comprobacionCredenciales.setPasswordEncoder(passwordEncoder);
		this.bloqueos = bloqueos;
	}

	@Override
	public Authentication authenticate(Authentication credenciales) {
		String email = credenciales.getName() == null ? "" : credenciales.getName();

		Authentication autenticado;
		try {
			autenticado = comprobacionCredenciales.authenticate(credenciales);
		} catch (BadCredentialsException excepcion) {
			// Contraseña incorrecta o correo inexistente (DaoAuthenticationProvider no los distingue)
			bloqueos.registrarIntentoFallido(email);
			throw new BadCredentialsException(CREDENCIALES_NO_VALIDAS);
		}

		if (!bloqueos.registrarAccesoCorrecto(email)) {
			// Contraseña correcta, pero la cuenta está bloqueada
			throw new BadCredentialsException(CREDENCIALES_NO_VALIDAS);
		}
		return autenticado;
	}

	@Override
	public boolean supports(Class<?> autenticacion) {
		return UsernamePasswordAuthenticationToken.class.isAssignableFrom(autenticacion);
	}
}
