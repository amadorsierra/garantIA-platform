package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/** Contador de intentos fallidos y bloqueo, con el repositorio simulado. */
class BloqueoCuentasServiceTest {

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);

	private Usuario lucia() {
		Usuario usuario = new Usuario("lucia", "lucia@correo.es", "hash");
		when(usuarios.buscarParaActualizar("lucia@correo.es")).thenReturn(Optional.of(usuario));
		when(usuarios.findByEmail("lucia@correo.es")).thenReturn(Optional.of(usuario));
		return usuario;
	}

	@Test
	void porDefectoSonCincoIntentosYQuinceMinutos() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 5, 15);

		assertThat(servicio.getIntentosMaximos()).isEqualTo(5);
		assertThat(servicio.getDuracionBloqueo()).isEqualTo(Duration.ofMinutes(15));
	}

	@Test
	void anotaElIntentoFallidoYLoGuarda() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 5, 15);
		Usuario usuario = lucia();

		servicio.registrarIntentoFallido("lucia@correo.es");

		assertThat(usuario.getIntentosFallidos()).isEqualTo(1);
		verify(usuarios).saveAndFlush(usuario);
	}

	@Test
	void buscaLaCuentaConElCorreoNormalizado() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 5, 15);
		Usuario usuario = lucia();

		servicio.registrarIntentoFallido("  LUCIA@Correo.es ");

		assertThat(usuario.getIntentosFallidos()).isEqualTo(1);
	}

	@Test
	void usaElNumeroDeIntentosYLaDuracionConfigurados() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 3, 30);
		Usuario usuario = lucia();
		LocalDateTime antes = LocalDateTime.now();

		servicio.registrarIntentoFallido("lucia@correo.es");
		servicio.registrarIntentoFallido("lucia@correo.es");
		assertThat(usuario.estaBloqueada(LocalDateTime.now())).isFalse();

		servicio.registrarIntentoFallido("lucia@correo.es");

		assertThat(usuario.estaBloqueada(LocalDateTime.now())).isTrue();
		assertThat(usuario.getBloqueadaHasta())
				.isAfterOrEqualTo(antes.plusMinutes(30))
				.isBeforeOrEqualTo(LocalDateTime.now().plusMinutes(30));
	}

	@Test
	void unCorreoQueNoEsDeNingunaCuentaNoHaceNada() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 5, 15);
		when(usuarios.buscarParaActualizar("nadie@correo.es")).thenReturn(Optional.empty());

		servicio.registrarIntentoFallido("nadie@correo.es");

		verify(usuarios, never()).saveAndFlush(any());
	}

	@Test
	void unInicioCorrectoPoneElContadorACero() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 5, 15);
		Usuario usuario = lucia();
		servicio.registrarIntentoFallido("lucia@correo.es");
		servicio.registrarIntentoFallido("lucia@correo.es");

		servicio.registrarInicioCorrecto("lucia@correo.es");

		assertThat(usuario.getIntentosFallidos()).isZero();
	}

	@Test
	void unInicioCorrectoSinIntentosFallidosNoEscribeEnLaBaseDeDatos() {
		BloqueoCuentasService servicio = new BloqueoCuentasService(usuarios, 5, 15);
		lucia();

		servicio.registrarInicioCorrecto("lucia@correo.es");

		verify(usuarios, never()).saveAndFlush(any());
	}

	@Test
	void rechazaUnaConfiguracionNoValida() {
		assertThatThrownBy(() -> new BloqueoCuentasService(usuarios, 0, 15))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new BloqueoCuentasService(usuarios, 5, 0))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
