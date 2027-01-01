package es.uma.garantia.seguridad;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

/**
 * Comprueba el correo y la contraseña y avisa a BloqueoCuentasService del resultado.
 *
 * - Credenciales correctas: se pone a cero el contador de intentos fallidos (RF4).
 * - Contraseña incorrecta (BadCredentialsException): se anota un intento fallido (RF1, RF2).
 * - Cuenta bloqueada (LockedException): no se anota nada; el bloqueo no se alarga
 *   por seguir intentándolo, y la contraseña ni siquiera se comprueba.
 *
 * Se hace aquí, y no con los eventos de Spring Security, para que cada intento se cuente
 * exactamente una vez sin depender de cómo se encadenan los AuthenticationManager.
 */
public class AutenticacionConBloqueo implements AuthenticationManager {

	private final AuthenticationProvider proveedor;
	private final BloqueoCuentasService bloqueoCuentas;

	public AutenticacionConBloqueo(AuthenticationProvider proveedor, BloqueoCuentasService bloqueoCuentas) {
		this.proveedor = proveedor;
		this.bloqueoCuentas = bloqueoCuentas;
	}

	@Override
	public Authentication authenticate(Authentication credenciales) throws AuthenticationException {
		Authentication resultado;
		try {
			resultado = proveedor.authenticate(credenciales);
		} catch (BadCredentialsException excepcion) {
			bloqueoCuentas.registrarIntentoFallido(credenciales.getName());
			throw excepcion;
		}
		if (resultado == null) {
			// El proveedor no sabe comprobar este tipo de credenciales (HTTP Basic siempre usa correo y contraseña)
			throw new ProviderNotFoundException("Tipo de credenciales no admitido");
		}

		bloqueoCuentas.registrarInicioCorrecto(resultado.getName());
		return resultado;
	}
}
