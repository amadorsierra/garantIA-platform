package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import es.uma.garantia.PruebaIntegracion;
import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * RF2 · El número de intentos y la duración del bloqueo se cambian por configuración.
 * Aquí se arranca la aplicación con 2 intentos y 1 minuto en lugar de 5 y 15.
 */
@TestPropertySource(properties = {
		"garantia.bloqueo.intentos-maximos=2",
		"garantia.bloqueo.minutos-bloqueo=1"
})
class BloqueoCuentasConfiguracionTest extends PruebaIntegracion {

	private static final String LUCIA = "lucia@correo.es";

	@Autowired
	private UsuarioRepository usuarios;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private BloqueoCuentasService bloqueoCuentas;

	@BeforeEach
	void crearCuenta() {
		usuarios.saveAndFlush(new Usuario("lucia", LUCIA, passwordEncoder.encode(PASSWORD)));
	}

	@Test
	void seLeeLaConfiguracion() {
		assertThat(bloqueoCuentas.getIntentosMaximos()).isEqualTo(2);
		assertThat(bloqueoCuentas.getDuracionBloqueo()).isEqualTo(Duration.ofMinutes(1));
	}

	@Test
	void seBloqueaConElNumeroDeIntentosYLaDuracionConfigurados() throws Exception {
		LocalDateTime antes = LocalDateTime.now();
		for (int i = 0; i < 2; i++) {
			mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, "Incorrecta99")))
					.andExpect(status().isUnauthorized());
		}
		LocalDateTime despues = LocalDateTime.now();

		mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, PASSWORD)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_CUENTA_BLOQUEADA));

		entityManager.flush();
		LocalDateTime bloqueadaHasta = jdbc.queryForObject(
				"SELECT bloqueada_hasta FROM usuarios WHERE email = ?", LocalDateTime.class, LUCIA);
		assertThat(bloqueadaHasta)
				.isAfterOrEqualTo(antes.plusMinutes(1).minusSeconds(1))
				.isBeforeOrEqualTo(despues.plusMinutes(1).plusSeconds(1));
	}
}
