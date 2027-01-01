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

import es.uma.garantia.RelojAjustable;
import es.uma.garantia.RelojDePruebas;
import es.uma.garantia.seguridad.EventoSeguridadRepository;
import es.uma.garantia.seguridad.RegistroEventosSeguridad;
import es.uma.garantia.seguridad.TipoEventoSeguridad;
import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/** Desbloqueo de cuentas por el Administrador, sin base de datos (P6, P8). */
class GestionBloqueosServiceTest {

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
	private final EventoSeguridadRepository eventos = mock(EventoSeguridadRepository.class);
	private final RegistroEventosSeguridad registroEventos = mock(RegistroEventosSeguridad.class);
	private final RelojAjustable reloj = new RelojAjustable(RelojDePruebas.INICIO);
	private final GestionBloqueosService servicio =
			new GestionBloqueosService(usuarios, eventos, registroEventos, reloj);

	private Usuario luciaBloqueada() {
		Usuario usuario = new Usuario("lucia", "lucia@correo.es", "hash");
		for (int i = 0; i < 5; i++) {
			usuario.anotarIntentoFallido(LocalDateTime.now(reloj), 5, Duration.ofMinutes(15));
		}
		when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
		return usuario;
	}

	@Test
	void desbloqueaLaCuentaYPoneElContadorACero() {
		Usuario lucia = luciaBloqueada();

		EstadoBloqueoVista estado = servicio.desbloquear(7L, "admin@garantia.es");

		assertThat(lucia.estaBloqueada(LocalDateTime.now(reloj))).isFalse();
		assertThat(lucia.getIntentosFallidos()).isZero();
		assertThat(estado.bloqueada()).isFalse();
		assertThat(estado.intentosFallidos()).isZero();
		assertThat(estado.bloqueadaHasta()).isNull();
		verify(usuarios).save(lucia);
	}

	@Test
	void registraElDesbloqueoConElCorreoNormalizadoDelAdministrador() {
		Usuario lucia = luciaBloqueada();

		servicio.desbloquear(7L, " Admin@Garantia.es ");

		verify(registroEventos).registrar(TipoEventoSeguridad.DESBLOQUEO, lucia, "admin@garantia.es");
	}

	@Test
	void unaCuentaQueNoExisteDaError() {
		when(usuarios.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> servicio.desbloquear(99L, "admin@garantia.es"))
				.isInstanceOf(UsuarioNoEncontradoException.class);
		verify(usuarios, never()).save(any());
		verify(registroEventos, never()).registrar(any(), any(), any());
	}

	@Test
	void laVistaMuestraElFinDelBloqueoSoloMientrasDura() {
		Usuario lucia = luciaBloqueada();
		LocalDateTime ahora = LocalDateTime.now(reloj);

		EstadoBloqueoVista durante = EstadoBloqueoVista.de(lucia, ahora);
		EstadoBloqueoVista despues = EstadoBloqueoVista.de(lucia, ahora.plusMinutes(15));

		assertThat(durante.bloqueada()).isTrue();
		assertThat(durante.bloqueadaHasta()).isEqualTo(ahora.plusMinutes(15));
		assertThat(despues.bloqueada()).isFalse();
		assertThat(despues.bloqueadaHasta()).isNull();
	}
}
