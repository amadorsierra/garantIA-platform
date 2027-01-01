package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import es.uma.garantia.PruebaIntegracion;
import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * Bloqueo de cuentas por intentos fallidos, de punta a punta: peticiones HTTP Basic
 * contra la aplicación completa y PostgreSQL. Usa la configuración por defecto (5 intentos, 15 minutos).
 */
class BloqueoCuentasTest extends PruebaIntegracion {

	private static final String LUCIA = "lucia@correo.es";
	private static final String PABLO = "pablo@correo.es";
	private static final String INCORRECTA = "Incorrecta99";
	private static final int MAXIMO = 5;

	@Autowired
	private UsuarioRepository usuarios;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void crearCuentas() {
		usuarios.save(new Usuario("lucia", LUCIA, passwordEncoder.encode(PASSWORD)));
		usuarios.saveAndFlush(new Usuario("pablo", PABLO, passwordEncoder.encode(PASSWORD)));
	}

	private ResultActions entrar(String email, String password) throws Exception {
		return mvc.perform(get("/api/auth/yo").with(httpBasic(email, password)));
	}

	private void fallar(String email, int veces) throws Exception {
		for (int i = 0; i < veces; i++) {
			entrar(email, INCORRECTA).andExpect(status().isUnauthorized());
		}
	}

	private int intentosFallidos(String email) {
		entityManager.flush();
		return jdbc.queryForObject("SELECT intentos_fallidos FROM usuarios WHERE email = ?", Integer.class, email);
	}

	private LocalDateTime bloqueadaHasta(String email) {
		entityManager.flush();
		return jdbc.queryForObject("SELECT bloqueada_hasta FROM usuarios WHERE email = ?", LocalDateTime.class, email);
	}

	/** Cambia el fin del bloqueo directamente en la base de datos, como si hubiera pasado el tiempo. */
	private void terminarBloqueo(String email) {
		entityManager.flush();
		jdbc.update("UPDATE usuarios SET bloqueada_hasta = ? WHERE email = ?", LocalDateTime.now().minusMinutes(1), email);
		// Ver PruebaIntegracion.registrarConRol: que la siguiente petición lea la cuenta de la base de datos
		entityManager.clear();
	}

	// RF1 · Se cuentan los intentos fallidos de cada cuenta

	@Test
	void cadaIntentoFallidoSumaUnoAlContador() throws Exception {
		fallar(LUCIA, 3);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(3);
	}

	@Test
	void losIntentosSeCuentanPorCuenta() throws Exception {
		fallar(LUCIA, 2);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(2);
		assertThat(intentosFallidos(PABLO)).isZero();
	}

	@Test
	void elCorreoEnMayusculasCuentaParaLaMismaCuenta() throws Exception {
		fallar("LUCIA@Correo.es", 2);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(2);
	}

	@Test
	void conUnCorreoQueNoExisteSoloSeRespondeQueFaltaIniciarSesion() throws Exception {
		int cuentasAntes = contarUsuarios();

		for (int i = 0; i < MAXIMO + 1; i++) {
			entrar("nadie@correo.es", INCORRECTA)
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_SIN_SESION));
		}

		assertThat(contarUsuarios()).isEqualTo(cuentasAntes);
	}

	// RF2 · Con 5 intentos fallidos seguidos la cuenta se bloquea 15 minutos

	@Test
	void conUnIntentoMenosDelMaximoTodaviaSePuedeEntrar() throws Exception {
		fallar(LUCIA, MAXIMO - 1);

		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void alQuintoIntentoFallidoLaCuentaSeBloqueaQuinceMinutos() throws Exception {
		LocalDateTime antes = LocalDateTime.now();

		fallar(LUCIA, MAXIMO);

		LocalDateTime despues = LocalDateTime.now();
		assertThat(bloqueadaHasta(LUCIA))
				.isAfterOrEqualTo(antes.plusMinutes(15).minusSeconds(1))
				.isBeforeOrEqualTo(despues.plusMinutes(15).plusSeconds(1));
		assertThat(intentosFallidos(LUCIA)).isEqualTo(MAXIMO);
	}

	@Test
	void seguirIntentandoloConLaCuentaBloqueadaNoAlargaElBloqueo() throws Exception {
		fallar(LUCIA, MAXIMO);
		LocalDateTime finBloqueo = bloqueadaHasta(LUCIA);

		for (int i = 0; i < 3; i++) {
			entrar(LUCIA, INCORRECTA).andExpect(status().isUnauthorized());
		}

		assertThat(bloqueadaHasta(LUCIA)).isEqualTo(finBloqueo);
		assertThat(intentosFallidos(LUCIA)).isEqualTo(MAXIMO);
	}

	// RF3 · Mientras está bloqueada no se puede acceder con ella

	@Test
	void conLaCuentaBloqueadaNoSeEntraNiConLaContrasenaCorrecta() throws Exception {
		fallar(LUCIA, MAXIMO);

		entrar(LUCIA, PASSWORD)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_CUENTA_BLOQUEADA));
	}

	@Test
	void laCuentaBloqueadaTampocoAccedeAlRestoDeLaApi() throws Exception {
		fallar(LUCIA, MAXIMO);

		mvc.perform(get("/api/casos").with(httpBasic(LUCIA, PASSWORD)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_CUENTA_BLOQUEADA));
	}

	@Test
	void elBloqueoDeUnaCuentaNoAfectaALasDemas() throws Exception {
		fallar(LUCIA, MAXIMO);

		entrar(PABLO, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void alTerminarElBloqueoSePuedeVolverAEntrar() throws Exception {
		fallar(LUCIA, MAXIMO);
		terminarBloqueo(LUCIA);

		entrar(LUCIA, PASSWORD)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(LUCIA));

		assertThat(intentosFallidos(LUCIA)).isZero();
		assertThat(bloqueadaHasta(LUCIA)).isNull();
	}

	@Test
	void alTerminarElBloqueoSeTienenOtraVezTodosLosIntentos() throws Exception {
		fallar(LUCIA, MAXIMO);
		terminarBloqueo(LUCIA);

		fallar(LUCIA, 1);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(1);
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
	}

	// RF4 · Un inicio de sesión correcto pone el contador a cero

	@Test
	void unInicioDeSesionCorrectoPoneElContadorACero() throws Exception {
		fallar(LUCIA, MAXIMO - 1);

		entrar(LUCIA, PASSWORD).andExpect(status().isOk());

		assertThat(intentosFallidos(LUCIA)).isZero();
	}

	@Test
	void soloBloqueanLosIntentosFallidosSeguidos() throws Exception {
		fallar(LUCIA, MAXIMO - 1);
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
		fallar(LUCIA, MAXIMO - 1);

		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
		assertThat(bloqueadaHasta(LUCIA)).isNull();
	}
}
