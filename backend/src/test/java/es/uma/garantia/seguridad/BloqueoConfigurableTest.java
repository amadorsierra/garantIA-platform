package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import es.uma.garantia.PruebaIntegracion;
import es.uma.garantia.RelojAjustable;
import es.uma.garantia.RelojDePruebas;

/**
 * T11 · El umbral de intentos y la duración del bloqueo se toman de la configuración (RF2).
 *
 * La aplicación arranca con 3 intentos y 2 minutos en lugar de 5 y 15: el bloqueo tiene que
 * usar estos valores y no los de por defecto.
 */
@Import(RelojDePruebas.class)
@TestPropertySource(properties = {
		"garantia.bloqueo.umbral-intentos=3",
		"garantia.bloqueo.duracion-bloqueo=2m"
})
class BloqueoConfigurableTest extends PruebaIntegracion {

	private static final String LUCIA = "lucia@correo.es";
	private static final String INCORRECTA = "Incorrecta999";

	@Autowired
	private RelojAjustable reloj;

	@Autowired
	private PropiedadesBloqueo propiedades;

	@BeforeEach
	void preparar() throws Exception {
		reloj.fijar(RelojDePruebas.INICIO);
		registrar("lucia", LUCIA);
	}

	private ResultActions entrar(String password) throws Exception {
		return mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, password)));
	}

	private void fallar(int veces) throws Exception {
		for (int i = 0; i < veces; i++) {
			entrar(INCORRECTA).andExpect(status().isUnauthorized());
		}
	}

	private LocalDateTime bloqueadaHasta() {
		entityManager.flush();
		return jdbc.queryForObject("SELECT bloqueada_hasta FROM usuarios WHERE email = ?", LocalDateTime.class, LUCIA);
	}

	@Test
	void t11_seLeenLosValoresConfigurados() {
		assertThat(propiedades.umbralIntentos()).isEqualTo(3);
		assertThat(propiedades.duracionBloqueo()).isEqualTo(Duration.ofMinutes(2));
	}

	@Test
	void t11_seBloqueaAlLlegarAlUmbralConfiguradoYNoAntes() throws Exception {
		fallar(2);
		assertThat(bloqueadaHasta()).as("con 2 fallos todavía no").isNull();
		entrar(PASSWORD).andExpect(status().isOk());

		fallar(3);

		assertThat(bloqueadaHasta()).as("con 3 fallos sí (con el valor por defecto, 5, no se bloquearía)")
				.isEqualTo(LocalDateTime.now(reloj).plusMinutes(2));
		entrar(PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void t11_elBloqueoDuraLoConfigurado() throws Exception {
		fallar(3);

		reloj.avanzar(Duration.ofMinutes(2).minusSeconds(1));
		entrar(PASSWORD).andExpect(status().isUnauthorized());

		// Con el valor por defecto (15 minutos) seguiría bloqueada
		reloj.avanzar(Duration.ofSeconds(1));
		entrar(PASSWORD).andExpect(status().isOk());
	}
}
