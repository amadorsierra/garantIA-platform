package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

/** Parámetros del bloqueo de cuentas: valores por defecto, configuración y valores no válidos (RF2). */
class PropiedadesBloqueoTest {

	private PropiedadesBloqueo leer(Map<String, String> configuracion) {
		Binder binder = new Binder(new MapConfigurationPropertySource(configuracion));
		return binder.bindOrCreate("garantia.bloqueo", PropiedadesBloqueo.class);
	}

	@Test
	void sinConfiguracionSonCincoIntentosYQuinceMinutos() {
		PropiedadesBloqueo propiedades = leer(Map.of());

		assertThat(propiedades.umbralIntentos()).isEqualTo(5);
		assertThat(propiedades.duracionBloqueo()).isEqualTo(Duration.ofMinutes(15));
	}

	@Test
	void seLeenLosValoresConfigurados() {
		PropiedadesBloqueo propiedades = leer(Map.of(
				"garantia.bloqueo.umbral-intentos", "3",
				"garantia.bloqueo.duracion-bloqueo", "1h"));

		assertThat(propiedades.umbralIntentos()).isEqualTo(3);
		assertThat(propiedades.duracionBloqueo()).isEqualTo(Duration.ofHours(1));
	}

	@Test
	void unUmbralMenorQueUnoNoSeAdmite() {
		assertThatThrownBy(() -> new PropiedadesBloqueo(0, Duration.ofMinutes(15)))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("umbral-intentos");
	}

	@Test
	void unaDuracionCeroONegativaNoSeAdmite() {
		assertThatThrownBy(() -> new PropiedadesBloqueo(5, Duration.ZERO))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("duracion-bloqueo");
		assertThatThrownBy(() -> new PropiedadesBloqueo(5, Duration.ofMinutes(-1)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PropiedadesBloqueo(5, null))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
