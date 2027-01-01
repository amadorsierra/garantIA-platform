package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

/** Qué se anota en BloqueoCuentasService según el resultado de comprobar las credenciales. */
class AutenticacionConBloqueoTest {

	private final AuthenticationProvider proveedor = mock(AuthenticationProvider.class);
	private final BloqueoCuentasService bloqueoCuentas = mock(BloqueoCuentasService.class);
	private final AutenticacionConBloqueo autenticacion = new AutenticacionConBloqueo(proveedor, bloqueoCuentas);

	private final Authentication credenciales =
			UsernamePasswordAuthenticationToken.unauthenticated("Lucia@correo.es", "Clave1234");

	@Test
	void conCredencialesCorrectasPoneElContadorACero() {
		Authentication autenticada =
				UsernamePasswordAuthenticationToken.authenticated("lucia@correo.es", null, List.of());
		when(proveedor.authenticate(any())).thenReturn(autenticada);

		Authentication resultado = autenticacion.authenticate(credenciales);

		assertThat(resultado).isSameAs(autenticada);
		verify(bloqueoCuentas).registrarInicioCorrecto("lucia@correo.es");
		verify(bloqueoCuentas, never()).registrarIntentoFallido(anyString());
	}

	@Test
	void conContrasenaIncorrectaAnotaUnIntentoFallido() {
		when(proveedor.authenticate(any())).thenThrow(new BadCredentialsException("Credenciales incorrectas"));

		assertThatThrownBy(() -> autenticacion.authenticate(credenciales))
				.isInstanceOf(BadCredentialsException.class);

		verify(bloqueoCuentas).registrarIntentoFallido("Lucia@correo.es");
		verify(bloqueoCuentas, never()).registrarInicioCorrecto(anyString());
	}

	@Test
	void conLaCuentaBloqueadaNoAnotaNada() {
		when(proveedor.authenticate(any())).thenThrow(new LockedException("Cuenta bloqueada"));

		assertThatThrownBy(() -> autenticacion.authenticate(credenciales))
				.isInstanceOf(LockedException.class);

		verify(bloqueoCuentas, never()).registrarIntentoFallido(anyString());
		verify(bloqueoCuentas, never()).registrarInicioCorrecto(anyString());
	}
}
