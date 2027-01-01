package es.uma.garantia.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** Reglas del bloqueo de cuentas en la entidad Usuario (patrón Account Lockout, P1, P2, P5, P6, P7). */
class UsuarioBloqueoTest {

	private static final int UMBRAL = 5;
	private static final Duration DURACION = Duration.ofMinutes(15);
	private static final LocalDateTime AHORA = LocalDateTime.of(2026, 3, 2, 10, 0);

	private final Usuario usuario = new Usuario("lucia", "lucia@correo.es", "hash");

	private void fallar(int veces, LocalDateTime cuando) {
		for (int i = 0; i < veces; i++) {
			usuario.anotarIntentoFallido(cuando, UMBRAL, DURACION);
		}
	}

	@Test
	void unaCuentaNuevaNoEstaBloqueadaNiTieneIntentos() {
		assertThat(usuario.getIntentosFallidos()).isZero();
		assertThat(usuario.getBloqueadaHasta()).isNull();
		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
		assertThat(usuario.tieneIntentosFallidos()).isFalse();
	}

	@Test
	void cuentaLosIntentosFallidosConsecutivos() {
		fallar(3, AHORA);

		assertThat(usuario.getIntentosFallidos()).isEqualTo(3);
		assertThat(usuario.tieneIntentosFallidos()).isTrue();
	}

	@Test
	void conUnIntentoMenosDelUmbralNoSeBloquea() {
		fallar(UMBRAL - 1, AHORA);

		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
		assertThat(usuario.getBloqueadaHasta()).isNull();
	}

	@Test
	void alLlegarAlUmbralSeBloqueaDuranteLaDuracionConfigurada() {
		fallar(UMBRAL - 1, AHORA);

		boolean seHaBloqueado = usuario.anotarIntentoFallido(AHORA, UMBRAL, DURACION);

		assertThat(seHaBloqueado).isTrue();
		assertThat(usuario.estaBloqueada(AHORA)).isTrue();
		assertThat(usuario.getBloqueadaHasta()).isEqualTo(AHORA.plus(DURACION));
	}

	@Test
	void losIntentosAnterioresAlUltimoNoDicenQueSeHaBloqueado() {
		for (int i = 1; i < UMBRAL; i++) {
			assertThat(usuario.anotarIntentoFallido(AHORA, UMBRAL, DURACION)).as("intento %d", i).isFalse();
		}
	}

	@Test
	void usaElUmbralYLaDuracionQueRecibe() {
		usuario.anotarIntentoFallido(AHORA, 2, Duration.ofMinutes(1));
		assertThat(usuario.estaBloqueada(AHORA)).isFalse();

		usuario.anotarIntentoFallido(AHORA, 2, Duration.ofMinutes(1));

		assertThat(usuario.getBloqueadaHasta()).isEqualTo(AHORA.plusMinutes(1));
	}

	@Test
	void sigueBloqueadaHastaJustoAntesDeQueTermineElBloqueo() {
		fallar(UMBRAL, AHORA);

		assertThat(usuario.estaBloqueada(AHORA.plus(DURACION).minusNanos(1))).isTrue();
	}

	@Test
	void elBloqueoExpiraSoloAlPasarLaDuracion() {
		fallar(UMBRAL, AHORA);

		assertThat(usuario.estaBloqueada(AHORA.plus(DURACION))).isFalse();
		assertThat(usuario.estaBloqueada(AHORA.plus(DURACION).plusHours(5))).isFalse();
	}

	@Test
	void conLaCuentaBloqueadaNoSePuedenAnotarIntentosNiAlargarElBloqueo() {
		fallar(UMBRAL, AHORA);
		LocalDateTime finBloqueo = usuario.getBloqueadaHasta();

		assertThatThrownBy(() -> usuario.anotarIntentoFallido(AHORA.plusMinutes(5), UMBRAL, DURACION))
				.isInstanceOf(IllegalStateException.class);
		assertThat(usuario.getBloqueadaHasta()).isEqualTo(finBloqueo);
		assertThat(usuario.getIntentosFallidos()).isEqualTo(UMBRAL);
	}

	@Test
	void trasExpirarElBloqueoUnFalloNoVuelveABloquearla() {
		fallar(UMBRAL, AHORA);
		LocalDateTime despues = AHORA.plus(DURACION);

		boolean seHaBloqueado = usuario.anotarIntentoFallido(despues, UMBRAL, DURACION);

		assertThat(seHaBloqueado).isFalse();
		assertThat(usuario.getIntentosFallidos()).isEqualTo(1);
		assertThat(usuario.estaBloqueada(despues)).isFalse();
	}

	@Test
	void reiniciarPoneElContadorACeroYQuitaElBloqueo() {
		fallar(UMBRAL, AHORA);

		usuario.reiniciarBloqueo();

		assertThat(usuario.getIntentosFallidos()).isZero();
		assertThat(usuario.getBloqueadaHasta()).isNull();
		assertThat(usuario.estaBloqueada(AHORA)).isFalse();
		assertThat(usuario.tieneIntentosFallidos()).isFalse();
	}
}
