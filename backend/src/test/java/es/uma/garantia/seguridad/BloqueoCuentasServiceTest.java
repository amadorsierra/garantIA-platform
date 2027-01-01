package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import es.uma.garantia.RelojAjustable;
import es.uma.garantia.RelojDePruebas;
import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/** Lógica del bloqueo de cuentas sin base de datos (patrón Account Lockout, P1, P2, P3, P5, P7). */
class BloqueoCuentasServiceTest {

	private static final String EMAIL = "lucia@correo.es";

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
	private final RegistroEventosSeguridad eventos = mock(RegistroEventosSeguridad.class);
	private final RelojAjustable reloj = new RelojAjustable(RelojDePruebas.INICIO);
	private final PropiedadesBloqueo propiedades = new PropiedadesBloqueo(5, Duration.ofMinutes(15));
	private final BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, eventos, propiedades, reloj);

	private Usuario lucia;

	@BeforeEach
	void crearCuenta() {
		lucia = new Usuario("lucia", EMAIL, "hash");
		when(usuarios.buscarParaActualizar(EMAIL)).thenReturn(Optional.of(lucia));
	}

	private LocalDateTime ahora() {
		return LocalDateTime.now(reloj);
	}

	private void fallar(int veces) {
		for (int i = 0; i < veces; i++) {
			servicio.registrarIntentoFallido(EMAIL);
		}
	}

	@Test
	void unFalloSumaUnIntentoYSeRegistra() {
		servicio.registrarIntentoFallido(EMAIL);

		assertThat(lucia.getIntentosFallidos()).isEqualTo(1);
		verify(usuarios).save(lucia);
		verify(eventos).registrar(TipoEventoSeguridad.INTENTO_FALLIDO, lucia);
		verify(eventos, never()).registrar(TipoEventoSeguridad.BLOQUEO, lucia);
	}

	@Test
	void buscaLaCuentaConElCorreoNormalizado() {
		servicio.registrarIntentoFallido("  LUCIA@Correo.es ");

		assertThat(lucia.getIntentosFallidos()).isEqualTo(1);
	}

	@Test
	void alLlegarAlUmbralBloqueaLaCuentaYRegistraElBloqueo() {
		fallar(5);

		assertThat(lucia.estaBloqueada(ahora())).isTrue();
		assertThat(lucia.getBloqueadaHasta()).isEqualTo(ahora().plusMinutes(15));
		InOrder orden = inOrder(eventos);
		orden.verify(eventos, times(5)).registrar(TipoEventoSeguridad.INTENTO_FALLIDO, lucia);
		orden.verify(eventos).registrar(TipoEventoSeguridad.BLOQUEO, lucia);
	}

	@Test
	void conUnFalloMenosDelUmbralNoBloquea() {
		fallar(4);

		assertThat(lucia.estaBloqueada(ahora())).isFalse();
		verify(eventos, never()).registrar(TipoEventoSeguridad.BLOQUEO, lucia);
	}

	@Test
	void conLaCuentaBloqueadaLosFallosNoCuentanNiAlarganElBloqueo() {
		fallar(5);
		LocalDateTime finBloqueo = lucia.getBloqueadaHasta();
		reloj.avanzar(Duration.ofMinutes(10));

		fallar(3);

		assertThat(lucia.getIntentosFallidos()).isEqualTo(5);
		assertThat(lucia.getBloqueadaHasta()).isEqualTo(finBloqueo);
		verify(eventos, times(3)).registrar(TipoEventoSeguridad.ACCESO_RECHAZADO_BLOQUEO, lucia);
	}

	@Test
	void conLaCuentaBloqueadaLaContrasenaCorrectaSeRechaza() {
		fallar(5);

		boolean permitido = servicio.registrarAccesoCorrecto(EMAIL);

		assertThat(permitido).isFalse();
		assertThat(lucia.getIntentosFallidos()).as("el contador no se reinicia").isEqualTo(5);
		assertThat(lucia.estaBloqueada(ahora())).isTrue();
		verify(eventos).registrar(TipoEventoSeguridad.ACCESO_RECHAZADO_BLOQUEO, lucia);
	}

	@Test
	void unAccesoCorrectoPoneElContadorACero() {
		fallar(4);

		boolean permitido = servicio.registrarAccesoCorrecto(EMAIL);

		assertThat(permitido).isTrue();
		assertThat(lucia.getIntentosFallidos()).isZero();
	}

	@Test
	void unAccesoCorrectoSinFallosPreviosNoEscribeEnLaBaseDeDatos() {
		boolean permitido = servicio.registrarAccesoCorrecto(EMAIL);

		assertThat(permitido).isTrue();
		verify(usuarios, never()).save(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void sinReinicioLosFallosSeAcumulanPeroConAccesoCorrectoEnMedioNo() {
		fallar(4);
		servicio.registrarAccesoCorrecto(EMAIL);
		fallar(4);

		assertThat(lucia.estaBloqueada(ahora())).isFalse();
		assertThat(lucia.getIntentosFallidos()).isEqualTo(4);
	}

	@Test
	void alPasarLaDuracionElBloqueoExpiraYLaContrasenaCorrectaVuelveAValer() {
		fallar(5);
		reloj.avanzar(Duration.ofMinutes(15).minusSeconds(1));
		assertThat(servicio.registrarAccesoCorrecto(EMAIL)).as("un segundo antes de expirar").isFalse();

		reloj.avanzar(Duration.ofSeconds(1));

		assertThat(servicio.registrarAccesoCorrecto(EMAIL)).isTrue();
		assertThat(lucia.getIntentosFallidos()).isZero();
		assertThat(lucia.getBloqueadaHasta()).isNull();
	}

	@Test
	void unCorreoQueNoExisteNoGuardaNadaNiRegistraEventos() {
		when(usuarios.buscarParaActualizar("nadie@correo.es")).thenReturn(Optional.empty());

		servicio.registrarIntentoFallido("nadie@correo.es");

		verify(usuarios, never()).save(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void siLaCuentaDesapareceTrasComprobarLaContrasenaNoSePermiteElAcceso() {
		when(usuarios.buscarParaActualizar("nadie@correo.es")).thenReturn(Optional.empty());

		assertThat(servicio.registrarAccesoCorrecto("nadie@correo.es")).isFalse();
	}

	@Test
	void usaElUmbralYLaDuracionConfigurados() {
		BloqueoCuentasService otro = new BloqueoCuentasService(usuarios, eventos,
				new PropiedadesBloqueo(2, Duration.ofMinutes(3)), reloj);

		otro.registrarIntentoFallido(EMAIL);
		assertThat(lucia.estaBloqueada(ahora())).isFalse();
		otro.registrarIntentoFallido(EMAIL);

		assertThat(lucia.getBloqueadaHasta()).isEqualTo(ahora().plusMinutes(3));
	}
}
