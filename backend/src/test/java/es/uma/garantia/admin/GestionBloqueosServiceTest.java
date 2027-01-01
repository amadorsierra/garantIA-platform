package es.uma.garantia.admin;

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

class GestionBloqueosServiceTest {

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
	private final GestionBloqueosService servicio = new GestionBloqueosService(usuarios);

	private Usuario lucia() {
		Usuario usuario = new Usuario("lucia", "lucia@correo.es", "hash");
		when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
		return usuario;
	}

	@Test
	void desbloqueaLaCuentaYLaGuarda() {
		Usuario usuario = lucia();
		usuario.registrarIntentoFallido(1, Duration.ofMinutes(15), LocalDateTime.now());

		servicio.desbloquear(7L, "admin@garantia.es");

		assertThat(usuario.estaBloqueada(LocalDateTime.now())).isFalse();
		assertThat(usuario.getIntentosFallidos()).isZero();
		verify(usuarios).save(usuario);
	}

	@Test
	void siNoEstaBloqueadaNoGuardaNada() {
		lucia();

		servicio.desbloquear(7L, "admin@garantia.es");

		verify(usuarios, never()).save(any());
	}

	@Test
	void fallaSiLaCuentaNoExiste() {
		when(usuarios.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> servicio.desbloquear(99L, "admin@garantia.es"))
				.isInstanceOf(UsuarioNoEncontradoException.class);
	}
}
