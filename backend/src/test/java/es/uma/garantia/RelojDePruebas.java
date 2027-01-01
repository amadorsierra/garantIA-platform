package es.uma.garantia;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Sustituye el reloj de la aplicación por un RelojAjustable.
 * Se añade a una prueba de integración con @Import(RelojDePruebas.class).
 */
@TestConfiguration(proxyBeanMethods = false)
public class RelojDePruebas {

	public static final Instant INICIO = Instant.parse("2026-03-02T10:00:00Z");

	@Bean
	@Primary
	RelojAjustable relojAjustable() {
		return new RelojAjustable(INICIO);
	}
}
