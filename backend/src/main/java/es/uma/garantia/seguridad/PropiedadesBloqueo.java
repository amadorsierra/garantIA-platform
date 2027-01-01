package es.uma.garantia.seguridad;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Parámetros del bloqueo de cuentas (patrón Account Lockout, RF2).
 * Se configuran en application.yaml, no están fijos en el código:
 *
 * garantia.bloqueo.umbral-intentos   · intentos fallidos consecutivos que bloquean la cuenta (5)
 * garantia.bloqueo.duracion-bloqueo  · cuánto dura el bloqueo (15m)
 *
 * Si los valores no tienen sentido la aplicación no arranca: un umbral de 0 bloquearía todas
 * las cuentas y una duración de 0 desactivaría el bloqueo sin que nadie se diera cuenta.
 */
@ConfigurationProperties(prefix = "garantia.bloqueo")
public record PropiedadesBloqueo(
		@DefaultValue("5") int umbralIntentos,
		@DefaultValue("15m") Duration duracionBloqueo) {

	public PropiedadesBloqueo {
		if (umbralIntentos < 1) {
			throw new IllegalArgumentException(
					"garantia.bloqueo.umbral-intentos debe ser al menos 1 (valor: " + umbralIntentos + ")");
		}
		if (duracionBloqueo == null || duracionBloqueo.isZero() || duracionBloqueo.isNegative()) {
			throw new IllegalArgumentException(
					"garantia.bloqueo.duracion-bloqueo debe ser mayor que cero (valor: " + duracionBloqueo + ")");
		}
	}
}
