package es.uma.garantia.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** Reglas del bloqueo de cuentas en el modelo de usuario, sin base de datos. */
class UsuarioBloqueoTest {

	private static final int MAXIMO = 5;
	private static final Duration QUINCE_MINUTOS = Duration.ofMinutes(15);
	private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 10, 0);

	private final Usuario usuario = new Usuario("lucia", "lucia@correo.es", "hash");

	private void fallar(int veces, LocalDateTime momento) {
		for (int i = 0; i < veces; i++) {
			usuario.registrarIntentoFallido(MAXIMO, QUINCE_MINUTOS, momento);
		}
	}

	@Test
	void unaCuentaNuevaNoTieneIntentosNiBloqueo() {
		assertThat(usuario.getIntentosFallidos()).isZero();
		assertThat(usuario.getBloqueadaHasta()).isNull();
		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
		assertThat(usuario.tieneIntentosFallidosOBloqueo()).isFalse();
	}

	@Test
	void cadaIntentoFallidoSumaUno() {
		fallar(3, AHORA);

		assertThat(usuario.getIntentosFallidos()).isEqualTo(3);
		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
	}

	@Test
	void conUnIntentoMenosDelMaximoNoSeBloquea() {
		fallar(MAXIMO - 1, AHORA);

		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
		assertThat(usuario.getBloqueadaHasta()).isNull();
	}

	@Test
	void alLlegarAlMaximoSeBloqueaDuranteElTiempoIndicado() {
		fallar(MAXIMO - 1, AHORA);

		boolean bloqueada = usuario.registrarIntentoFallido(MAXIMO, QUINCE_MINUTOS, AHORA);

		assertThat(bloqueada).isTrue();
		assertThat(usuario.getBloqueadaHasta()).isEqualTo(AHORA.plusMinutes(15));
		assertThat(usuario.estaBloqueada(AHORA)).isTrue();
		assertThat(usuario.estaBloqueada(AHORA.plusMinutes(14).plusSeconds(59))).isTrue();
	}

	@Test
	void elBloqueoTerminaAlPasarElTiempo() {
		fallar(MAXIMO, AHORA);

		assertThat(usuario.estaBloqueada(AHORA.plusMinutes(15))).isFalse();
		assertThat(usuario.estaBloqueada(AHORA.plusHours(1))).isFalse();
	}

	@Test
	void trasUnBloqueoTerminadoSeVuelveAContarDesdeCero() {
		fallar(MAXIMO, AHORA);
		LocalDateTime despues = AHORA.plusMinutes(20);

		boolean bloqueada = usuario.registrarIntentoFallido(MAXIMO, QUINCE_MINUTOS, despues);

		assertThat(bloqueada).isFalse();
		assertThat(usuario.getIntentosFallidos()).isEqualTo(1);
		assertThat(usuario.getBloqueadaHasta()).isNull();
		assertThat(usuario.estaBloqueada(despues)).isFalse();
	}

	@Test
	void unInicioDeSesionCorrectoPoneElContadorACero() {
		fallar(MAXIMO - 1, AHORA);

		usuario.registrarInicioCorrecto();

		assertThat(usuario.getIntentosFallidos()).isZero();
		assertThat(usuario.tieneIntentosFallidosOBloqueo()).isFalse();
	}

	@Test
	void losIntentosDebenSerSeguidosParaBloquear() {
		fallar(MAXIMO - 1, AHORA);
		usuario.registrarInicioCorrecto();
		fallar(MAXIMO - 1, AHORA);

		assertThat(usuario.getIntentosFallidos()).isEqualTo(MAXIMO - 1);
		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
	}

	@Test
	void desbloquearQuitaElBloqueoYElContador() {
		fallar(MAXIMO, AHORA);

		usuario.desbloquear();

		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
		assertThat(usuario.getBloqueadaHasta()).isNull();
		assertThat(usuario.getIntentosFallidos()).isZero();
	}

	@Test
	void elMaximoYLaDuracionSonLosQueSeIndiquen() {
		usuario.registrarIntentoFallido(2, Duration.ofMinutes(1), AHORA);
		boolean bloqueada = usuario.registrarIntentoFallido(2, Duration.ofMinutes(1), AHORA);

		assertThat(bloqueada).isTrue();
		assertThat(usuario.getBloqueadaHasta()).isEqualTo(AHORA.plusMinutes(1));
	}
}
