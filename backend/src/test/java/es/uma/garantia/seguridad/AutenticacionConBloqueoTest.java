package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * Autenticación con bloqueo, sin base de datos: qué hace con cada intento
 * y que todos los rechazos son iguales (P3, P4).
 */
class AutenticacionConBloqueoTest {

	private static final String EMAIL = "lucia@correo.es";
	private static final String PASSWORD = "Clave1234";

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
	private final BloqueoCuentasService bloqueos = mock(BloqueoCuentasService.class);
	private final ContadorComprobaciones passwordEncoder = new ContadorComprobaciones();
	private AutenticacionConBloqueo autenticacion;

	@BeforeEach
	void preparar() {
		Usuario lucia = new Usuario("lucia", EMAIL, new BCryptPasswordEncoder(4).encode(PASSWORD));
		when(usuarios.findByEmail(EMAIL)).thenReturn(Optional.of(lucia));
		when(usuarios.findByEmail("nadie@correo.es")).thenReturn(Optional.empty());
		when(bloqueos.registrarAccesoCorrecto(anyString())).thenReturn(true);

		autenticacion = new AutenticacionConBloqueo(new UsuarioDetailsService(usuarios), passwordEncoder, bloqueos);
	}

	private Authentication intentar(String email, String password) {
		return autenticacion.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
	}

	private Throwable rechazo(String email, String password) {
		return catchThrowable(() -> intentar(email, password));
	}

	@Test
	void conCredencialesCorrectasYCuentaNoBloqueadaEntra() {
		Authentication resultado = intentar(EMAIL, PASSWORD);

		assertThat(resultado.isAuthenticated()).isTrue();
		assertThat(resultado.getName()).isEqualTo(EMAIL);
		verify(bloqueos).registrarAccesoCorrecto(EMAIL);
		verify(bloqueos, never()).registrarIntentoFallido(anyString());
	}

	@Test
	void conContrasenaIncorrectaSeRechazaYSeAnotaElFallo() {
		Throwable error = rechazo(EMAIL, "Incorrecta999");

		assertThat(error).isInstanceOf(BadCredentialsException.class);
		verify(bloqueos).registrarIntentoFallido(EMAIL);
		verify(bloqueos, never()).registrarAccesoCorrecto(anyString());
	}

	@Test
	void conUnCorreoQueNoExisteSeRechazaIgual() {
		Throwable error = rechazo("nadie@correo.es", PASSWORD);

		assertThat(error).isInstanceOf(BadCredentialsException.class);
		verify(bloqueos).registrarIntentoFallido("nadie@correo.es");
	}

	@Test
	void conLaCuentaBloqueadaSeRechazaAunqueLaContrasenaSeaCorrecta() {
		when(bloqueos.registrarAccesoCorrecto(EMAIL)).thenReturn(false);

		Throwable error = rechazo(EMAIL, PASSWORD);

		assertThat(error).isInstanceOf(BadCredentialsException.class);
	}

	@Test
	void losTresRechazosSonLaMismaExcepcionConElMismoMensaje() {
		Throwable incorrecta = rechazo(EMAIL, "Incorrecta999");
		Throwable inexistente = rechazo("nadie@correo.es", PASSWORD);
		when(bloqueos.registrarAccesoCorrecto(EMAIL)).thenReturn(false);
		Throwable bloqueada = rechazo(EMAIL, PASSWORD);

		for (Throwable error : new Throwable[] { incorrecta, inexistente, bloqueada }) {
			assertThat(error).isExactlyInstanceOf(BadCredentialsException.class)
					.hasMessage(AutenticacionConBloqueo.CREDENCIALES_NO_VALIDAS);
		}
	}

	@Test
	void conLaCuentaBloqueadaTambienSeCompruebaLaContrasena() {
		// Misma cantidad de trabajo con BCrypt que con una contraseña incorrecta:
		// el tiempo de respuesta no delata que la cuenta está bloqueada
		when(bloqueos.registrarAccesoCorrecto(EMAIL)).thenReturn(false);

		rechazo(EMAIL, PASSWORD);

		assertThat(passwordEncoder.comprobaciones).isEqualTo(1);
	}

	@Test
	void conContrasenaIncorrectaOCorreoInexistenteSeHaceLaMismaComprobacion() {
		rechazo(EMAIL, "Incorrecta999");
		assertThat(passwordEncoder.comprobaciones).isEqualTo(1);

		rechazo("nadie@correo.es", PASSWORD);
		assertThat(passwordEncoder.comprobaciones).isEqualTo(2);
	}

	/** BCrypt de coste bajo (para que la prueba sea rápida) que cuenta las comprobaciones de contraseña. */
	private static class ContadorComprobaciones implements PasswordEncoder {

		private final PasswordEncoder bcrypt = new BCryptPasswordEncoder(4);
		private int comprobaciones;

		@Override
		public String encode(CharSequence password) {
			return bcrypt.encode(password);
		}

		@Override
		public boolean matches(CharSequence password, String hash) {
			comprobaciones++;
			return bcrypt.matches(password, hash);
		}
	}

	@Test
	void soloAdmiteAutenticacionConCorreoYContrasena() {
		assertThat(autenticacion.supports(UsernamePasswordAuthenticationToken.class)).isTrue();
		assertThat(autenticacion.supports(Authentication.class)).isFalse();
	}
}
