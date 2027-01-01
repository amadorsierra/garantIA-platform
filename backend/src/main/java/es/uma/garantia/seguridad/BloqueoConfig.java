package es.uma.garantia.seguridad;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración del bloqueo de cuentas.
 *
 * El reloj es un bean para que las pruebas puedan adelantar el tiempo y comprobar
 * que el bloqueo expira solo (P5) sin esperar 15 minutos.
 */
@Configuration
@EnableConfigurationProperties(PropiedadesBloqueo.class)
public class BloqueoConfig {

	@Bean
	Clock reloj() {
		return Clock.systemDefaultZone();
	}
}
