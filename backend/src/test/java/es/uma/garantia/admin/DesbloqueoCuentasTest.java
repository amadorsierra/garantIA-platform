package es.uma.garantia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import es.uma.garantia.PruebaIntegracion;
import es.uma.garantia.seguridad.RespuestasSeguridad;
import es.uma.garantia.seguridad.Rol;
import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/** RF5 · El Administrador desbloquea manualmente una cuenta bloqueada (DELETE /api/admin/usuarios/{id}/bloqueo). */
class DesbloqueoCuentasTest extends PruebaIntegracion {

	private static final String ADMIN = "admin@garantia.es";
	private static final String MODERADOR = "moderador@garantia.es";
	private static final String LUCIA = "lucia@correo.es";

	@Autowired
	private UsuarioRepository usuarios;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private Long idLucia;

	@BeforeEach
	void crearCuentas() {
		Usuario admin = new Usuario("admin", ADMIN, passwordEncoder.encode(PASSWORD));
		admin.cambiarRol(Rol.ADMINISTRADOR);
		usuarios.save(admin);
		Usuario moderador = new Usuario("moderador", MODERADOR, passwordEncoder.encode(PASSWORD));
		moderador.cambiarRol(Rol.MODERADOR);
		usuarios.save(moderador);
		idLucia = usuarios.saveAndFlush(new Usuario("lucia", LUCIA, passwordEncoder.encode(PASSWORD))).getId();
	}

	/** Bloquea la cuenta de Lucía como lo haría un atacante: 5 contraseñas incorrectas seguidas. */
	private void bloquearLucia() throws Exception {
		for (int i = 0; i < 5; i++) {
			mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, "Incorrecta99")))
					.andExpect(status().isUnauthorized());
		}
		mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, PASSWORD)))
				.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_CUENTA_BLOQUEADA));
	}

	private ResultActions desbloquear(Long id, String quien) throws Exception {
		return mvc.perform(delete("/api/admin/usuarios/{id}/bloqueo", id).with(httpBasic(quien, PASSWORD)));
	}

	@Test
	void elAdministradorVeQueLaCuentaEstaBloqueada() throws Exception {
		bloquearLucia();

		mvc.perform(get("/api/admin/usuarios").with(httpBasic(ADMIN, PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.email == '" + LUCIA + "')].bloqueada").value(true))
				.andExpect(jsonPath("$[?(@.email == '" + LUCIA + "')].bloqueadaHasta").value(hasItem(notNullValue())))
				.andExpect(jsonPath("$[?(@.email == '" + ADMIN + "')].bloqueada").value(false));
	}

	@Test
	void elAdministradorDesbloqueaLaCuentaYSePuedeVolverAEntrar() throws Exception {
		bloquearLucia();

		desbloquear(idLucia, ADMIN)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(LUCIA))
				.andExpect(jsonPath("$.bloqueada").value(false))
				.andExpect(jsonPath("$.bloqueadaHasta").isEmpty());

		mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, PASSWORD)))
				.andExpect(status().isOk());
	}

	@Test
	void alDesbloquearElContadorVuelveACero() throws Exception {
		bloquearLucia();

		desbloquear(idLucia, ADMIN).andExpect(status().isOk());

		entityManager.flush();
		assertThat(jdbc.queryForObject("SELECT intentos_fallidos FROM usuarios WHERE id = ?", Integer.class, idLucia))
				.isZero();
		assertThat(jdbc.queryForObject("SELECT bloqueada_hasta IS NULL FROM usuarios WHERE id = ?", Boolean.class, idLucia))
				.isTrue();
	}

	@Test
	void desbloquearUnaCuentaQueNoEstaBloqueadaNoEsUnError() throws Exception {
		desbloquear(idLucia, ADMIN)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bloqueada").value(false));
	}

	@Test
	void quienNoEsAdministradorNoPuedeDesbloquear() throws Exception {
		bloquearLucia();

		desbloquear(idLucia, MODERADOR)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_ACCESO_DENEGADO));

		mvc.perform(get("/api/auth/yo").with(httpBasic(LUCIA, PASSWORD)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void sinIniciarSesionNoSePuedeDesbloquear() throws Exception {
		mvc.perform(delete("/api/admin/usuarios/{id}/bloqueo", idLucia))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void unaCuentaQueNoExisteDevuelve404() throws Exception {
		desbloquear(987654L, ADMIN)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").value(UsuarioNoEncontradoException.MENSAJE));
	}
}
