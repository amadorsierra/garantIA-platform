package es.uma.garantia;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Reloj que las pruebas pueden parar y adelantar, para comprobar que el bloqueo
 * de cuentas expira solo sin esperar los minutos reales.
 */
public class RelojAjustable extends Clock {

	private Instant ahora;

	public RelojAjustable(Instant inicio) {
		this.ahora = inicio;
	}

	public synchronized void fijar(Instant instante) {
		this.ahora = instante;
	}

	public synchronized void avanzar(Duration tiempo) {
		this.ahora = this.ahora.plus(tiempo);
	}

	@Override
	public synchronized Instant instant() {
		return ahora;
	}

	@Override
	public ZoneId getZone() {
		return ZoneOffset.UTC;
	}

	@Override
	public Clock withZone(ZoneId zona) {
		return Clock.fixed(instant(), zona);
	}
}
