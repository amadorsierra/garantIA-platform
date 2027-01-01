package es.uma.garantia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import es.uma.garantia.PruebaIntegracion;
import es.uma.garantia.RelojAjustable;
import es.uma.garantia.RelojDePruebas;
import es.uma.garantia.admin.GestionBloqueosService;

/**
 * Bloqueo de cuentas por intentos fallidos (patrón Account Lockout) de principio a fin:
 * peticiones HTTP reales contra PostgreSQL. Cada prueba T1-T10 es la del DSM (security-dsm.puml)
 * y comprueba también los casos en que la propiedad de seguridad se incumpliría.
 *
 * El reloj de la aplicación es un RelojAjustable: las pruebas adelantan el tiempo para ver
 * que el bloqueo expira sin esperar los minutos reales.
 *
 * Los valores del umbral y la duración se leen de la configuración (PropiedadesBloqueo):
 * si se cambian en application.yaml, las pruebas siguen siendo válidas.
 */
@Import(RelojDePruebas.class)
@ExtendWith(OutputCaptureExtension.class)
class BloqueoCuentasTest extends PruebaIntegracion {

	private static final String LUCIA = "lucia@correo.es";
	private static final String PEDRO = "pedro@correo.es";
	private static final String MODERADOR = "moderador@garantia.es";
	private static final String ADMIN = "admin@garantia.es";
	private static final String NO_EXISTE = "nadie@correo.es";
	private static final String INCORRECTA = "Incorrecta999";

	@Autowired
	private RelojAjustable reloj;

	@Autowired
	private PropiedadesBloqueo propiedades;

	@Autowired
	private GestionBloqueosService gestionBloqueos;

	private int umbral;
	private Duration duracion;

	@BeforeEach
	void preparar() throws Exception {
		reloj.fijar(RelojDePruebas.INICIO);
		umbral = propiedades.umbralIntentos();
		duracion = propiedades.duracionBloqueo();

		registrar("lucia", LUCIA);
		registrar("pedro", PEDRO);
		registrarConRol("moderador", MODERADOR, "MODERADOR");
		registrarConRol("admin", ADMIN, "ADMINISTRADOR");
	}

	// ---------------------------------------------------------------- utilidades

	/** Inicio de sesión como lo hace el frontend. */
	private ResultActions entrar(String email, String password) throws Exception {
		return mvc.perform(get("/api/auth/yo").with(httpBasic(email, password)));
	}

	private void fallar(String email, int veces) throws Exception {
		for (int i = 0; i < veces; i++) {
			entrar(email, INCORRECTA).andExpect(status().isUnauthorized());
		}
	}

	private void bloquear(String email) throws Exception {
		fallar(email, umbral);
	}

	private ResultActions desbloquear(String administrador, String email) throws Exception {
		return mvc.perform(post("/api/admin/usuarios/{id}/desbloqueo", idDe(email))
				.with(httpBasic(administrador, PASSWORD)));
	}

	private LocalDateTime ahora() {
		return LocalDateTime.now(reloj);
	}

	/** La prueba corre en una sola transacción: hay que volcar los cambios de JPA antes de leer con SQL. */
	private int intentosFallidos(String email) {
		entityManager.flush();
		return jdbc.queryForObject("SELECT intentos_fallidos FROM usuarios WHERE email = ?", Integer.class, email);
	}

	private LocalDateTime bloqueadaHasta(String email) {
		entityManager.flush();
		return jdbc.queryForObject("SELECT bloqueada_hasta FROM usuarios WHERE email = ?", LocalDateTime.class,
				email);
	}

	private int contarEventos(String tipo, String email) {
		entityManager.flush();
		return jdbc.queryForObject("SELECT COUNT(*) FROM eventos_seguridad WHERE tipo = ? AND email_usuario = ?",
				Integer.class, tipo, email);
	}

	// ---------------------------------------------------------------- parámetros (RF2)

	@Test
	void losValoresPorDefectoSonCincoIntentosYQuinceMinutos() {
		assertThat(propiedades.umbralIntentos()).isEqualTo(5);
		assertThat(propiedades.duracionBloqueo()).isEqualTo(Duration.ofMinutes(15));
	}

	// ---------------------------------------------------------------- T1 · P1 recuento de fallos

	@Test
	void t1_conUnFalloMenosDelUmbralLaCuentaSigueHabilitadaYAdmiteLaContrasenaCorrecta() throws Exception {
		fallar(LUCIA, umbral - 1);

		assertThat(intentosFallidos(LUCIA)).as("se cuentan los fallos de la cuenta").isEqualTo(umbral - 1);
		assertThat(bloqueadaHasta(LUCIA)).as("todavía no se bloquea").isNull();
		entrar(LUCIA, PASSWORD)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(LUCIA));
	}

	@Test
	void t1_losFallosSeCuentanPorCuentaYNoAfectanAOtras() throws Exception {
		fallar(LUCIA, umbral - 1);
		fallar(PEDRO, 1);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(umbral - 1);
		assertThat(intentosFallidos(PEDRO)).isEqualTo(1);
		assertThat(intentosFallidos(MODERADOR)).isZero();
	}

	@Test
	void t1_elCorreoSeNormalizaAlContarLosFallos() throws Exception {
		fallar("  LUCIA@Correo.es ", 2);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(2);
	}

	// ---------------------------------------------------------------- T2 · P2 bloqueo al alcanzar el umbral

	@Test
	void t2_alLlegarAlUmbralLaCuentaQuedaBloqueadaDuranteLaDuracionConfigurada() throws Exception {
		bloquear(LUCIA);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(umbral);
		assertThat(bloqueadaHasta(LUCIA)).isEqualTo(ahora().plus(duracion));
		assertThat(contarEventos("BLOQUEO", LUCIA)).isEqualTo(1);
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void t2_elBloqueoDeUnaCuentaNoAfectaAOtras() throws Exception {
		bloquear(LUCIA);

		entrar(PEDRO, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void t2_elAdministradorVeLaCuentaEnLaListaDeBloqueadas() throws Exception {
		bloquear(LUCIA);

		mvc.perform(get("/api/admin/bloqueos").with(httpBasic(ADMIN, PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].email").value(LUCIA))
				.andExpect(jsonPath("$[0].bloqueada").value(true))
				.andExpect(jsonPath("$[0].intentosFallidos").value(umbral))
				.andExpect(jsonPath("$[0].bloqueadaHasta").isNotEmpty());
	}

	// ---------------------------------------------------------------- T3 / T4 · P3 sin acceso durante el bloqueo

	@Test
	void t3_conLaCuentaBloqueadaUnaContrasenaIncorrectaSeRechazaSinAlargarElBloqueo() throws Exception {
		bloquear(LUCIA);
		LocalDateTime finBloqueo = bloqueadaHasta(LUCIA);
		reloj.avanzar(Duration.ofMinutes(1));

		fallar(LUCIA, umbral * 2);

		assertThat(bloqueadaHasta(LUCIA)).as("los fallos durante el bloqueo no lo alargan").isEqualTo(finBloqueo);
		assertThat(intentosFallidos(LUCIA)).as("ni cuentan").isEqualTo(umbral);
		assertThat(contarEventos("ACCESO_RECHAZADO_BLOQUEO", LUCIA)).isEqualTo(umbral * 2);
	}

	@Test
	void t4_conLaCuentaBloqueadaLaContrasenaCorrectaSigueRechazada() throws Exception {
		bloquear(LUCIA);

		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());

		assertThat(intentosFallidos(LUCIA)).as("la contraseña correcta no reinicia el contador").isEqualTo(umbral);
		assertThat(bloqueadaHasta(LUCIA)).as("ni quita el bloqueo").isEqualTo(ahora().plus(duracion));
	}

	@Test
	void t4_conLaCuentaBloqueadaNingunEndpointAdmiteLaContrasenaCorrecta() throws Exception {
		bloquear(LUCIA);

		mvc.perform(get("/api/casos").with(httpBasic(LUCIA, PASSWORD))).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/casos/categorias").with(httpBasic(LUCIA, PASSWORD)))
				.andExpect(status().isUnauthorized());
		// Repetir la contraseña correcta varias veces tampoco sirve
		for (int i = 0; i < umbral; i++) {
			entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());
		}
	}

	@Test
	void t4_unAdministradorBloqueadoTampocoEntra() throws Exception {
		bloquear(ADMIN);

		mvc.perform(get("/api/admin/usuarios").with(httpBasic(ADMIN, PASSWORD)))
				.andExpect(status().isUnauthorized());
	}

	// ---------------------------------------------------------------- T5 / T6 · P6 desbloqueo autorizado

	@Test
	void t5_trasElDesbloqueoDelAdministradorLaContrasenaCorrectaVuelveAValer() throws Exception {
		bloquear(LUCIA);

		desbloquear(ADMIN, LUCIA)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(LUCIA))
				.andExpect(jsonPath("$.bloqueada").value(false))
				.andExpect(jsonPath("$.intentosFallidos").value(0));

		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void t5_elDesbloqueoPoneElContadorACero() throws Exception {
		bloquear(LUCIA);

		desbloquear(ADMIN, LUCIA).andExpect(status().isOk());

		assertThat(intentosFallidos(LUCIA)).isZero();
		assertThat(bloqueadaHasta(LUCIA)).isNull();
		// Con el contador a cero, un fallo menos del umbral no la vuelve a bloquear
		fallar(LUCIA, umbral - 1);
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
		mvc.perform(get("/api/admin/bloqueos").with(httpBasic(ADMIN, PASSWORD)))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void t5_desbloquearUnaCuentaQueNoExisteDevuelve404() throws Exception {
		mvc.perform(post("/api/admin/usuarios/{id}/desbloqueo", 987654L).with(httpBasic(ADMIN, PASSWORD)))
				.andExpect(status().isNotFound());
	}

	@Test
	void t6_unUsuarioSinRolAdministradorNoPuedeDesbloquear() throws Exception {
		bloquear(LUCIA);

		desbloquear(PEDRO, LUCIA).andExpect(status().isForbidden());
		desbloquear(MODERADOR, LUCIA).andExpect(status().isForbidden());

		assertThat(bloqueadaHasta(LUCIA)).as("la cuenta sigue bloqueada").isEqualTo(ahora().plus(duracion));
		assertThat(intentosFallidos(LUCIA)).isEqualTo(umbral);
		assertThat(contarEventos("DESBLOQUEO", LUCIA)).isZero();
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void t6_sinSesionNiConLaPropiaCuentaBloqueadaSePuedeDesbloquear() throws Exception {
		bloquear(LUCIA);

		mvc.perform(post("/api/admin/usuarios/{id}/desbloqueo", idDe(LUCIA))).andExpect(status().isUnauthorized());
		desbloquear(LUCIA, LUCIA).andExpect(status().isUnauthorized());

		assertThat(bloqueadaHasta(LUCIA)).isNotNull();
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void t6_sinRolAdministradorNoSeVeLaListaDeBloqueadas() throws Exception {
		mvc.perform(get("/api/admin/bloqueos").with(httpBasic(MODERADOR, PASSWORD)))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = MODERADOR, authorities = { "CASOS_LEER", "CONTENIDO_MODERAR" })
	void t6_elServicioDeDesbloqueoTambienExigeElPermisoDeAdministrador() {
		// Cuenta bloqueada directamente en la base de datos: aquí se prueba el servicio, no el filtro HTTP
		jdbc.update("UPDATE usuarios SET intentos_fallidos = ?, bloqueada_hasta = ? WHERE email = ?",
				umbral, ahora().plus(duracion), LUCIA);
		entityManager.clear();
		Long id = idDe(LUCIA);

		assertThatThrownBy(() -> gestionBloqueos.desbloquear(id, MODERADOR))
				.isInstanceOf(AccessDeniedException.class);

		assertThat(bloqueadaHasta(LUCIA)).isEqualTo(ahora().plus(duracion));
	}

	// ---------------------------------------------------------------- T7 · P4 respuesta indistinguible

	@Test
	void t7_contrasenaIncorrectaCorreoInexistenteYCuentaBloqueadaRespondenIgual() throws Exception {
		bloquear(LUCIA);

		MvcResult incorrecta = entrar(PEDRO, INCORRECTA).andReturn();
		MvcResult inexistente = entrar(NO_EXISTE, PASSWORD).andReturn();
		MvcResult bloqueadaConLaCorrecta = entrar(LUCIA, PASSWORD).andReturn();
		MvcResult bloqueadaConOtra = entrar(LUCIA, INCORRECTA).andReturn();

		String cuerpo = incorrecta.getResponse().getContentAsString(StandardCharsets.UTF_8);
		assertThat(incorrecta.getResponse().getStatus()).isEqualTo(401);
		assertThat(cuerpo).isEqualTo("{\"mensaje\": \"" + RespuestasSeguridad.MENSAJE_SIN_SESION + "\"}");

		for (MvcResult otra : List.of(inexistente, bloqueadaConLaCorrecta, bloqueadaConOtra)) {
			assertThat(otra.getResponse().getStatus()).isEqualTo(incorrecta.getResponse().getStatus());
			assertThat(otra.getResponse().getContentAsString(StandardCharsets.UTF_8)).isEqualTo(cuerpo);
			assertThat(otra.getResponse().getContentType()).isEqualTo(incorrecta.getResponse().getContentType());
			assertThat(new HashSet<>(otra.getResponse().getHeaderNames()))
					.isEqualTo(new HashSet<>(incorrecta.getResponse().getHeaderNames()));
		}
	}

	@Test
	void t7_ningunaRespuestaDeRechazoMencionaElBloqueo() throws Exception {
		bloquear(LUCIA);

		entrar(LUCIA, PASSWORD)
				.andExpect(status().isUnauthorized())
				.andExpect(header().doesNotExist("WWW-Authenticate"))
				.andExpect(jsonPath("$.mensaje").value(RespuestasSeguridad.MENSAJE_SIN_SESION))
				.andExpect(jsonPath("$.bloqueada").doesNotExist())
				.andExpect(jsonPath("$.bloqueadaHasta").doesNotExist());
	}

	@Test
	void t7_unCorreoQueNoExisteNoCreaContadoresNiEventos() throws Exception {
		fallar(NO_EXISTE, umbral + 1);

		entityManager.flush();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM eventos_seguridad", Integer.class)).isZero();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE email = ?", Integer.class, NO_EXISTE))
				.isZero();
	}

	// ---------------------------------------------------------------- T8 · P5 bloqueo temporal

	@Test
	void t8_alPasarLaDuracionDelBloqueoLaContrasenaCorrectaVuelveAAceptarse() throws Exception {
		bloquear(LUCIA);

		reloj.avanzar(duracion.minusSeconds(1));
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());

		reloj.avanzar(Duration.ofSeconds(1));
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());

		assertThat(intentosFallidos(LUCIA)).isZero();
		assertThat(bloqueadaHasta(LUCIA)).isNull();
	}

	@Test
	void t8_trasExpirarElBloqueoUnSoloFalloNoVuelveABloquear() throws Exception {
		bloquear(LUCIA);
		reloj.avanzar(duracion);

		fallar(LUCIA, 1);

		assertThat(intentosFallidos(LUCIA)).as("el contador empieza de nuevo").isEqualTo(1);
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void t8_trasExpirarElBloqueoLaCuentaSeVuelveABloquearSiSigueElAtaque() throws Exception {
		bloquear(LUCIA);
		reloj.avanzar(duracion);

		bloquear(LUCIA);

		assertThat(bloqueadaHasta(LUCIA)).isEqualTo(ahora().plus(duracion));
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());
	}

	// ---------------------------------------------------------------- T9 · P7 reinicio tras acceso correcto

	@Test
	void t9_unAccesoCorrectoEntreFallosEvitaElBloqueo() throws Exception {
		fallar(LUCIA, umbral - 1);
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
		assertThat(intentosFallidos(LUCIA)).as("el acceso correcto pone el contador a cero").isZero();

		fallar(LUCIA, umbral - 1);

		assertThat(intentosFallidos(LUCIA)).isEqualTo(umbral - 1);
		assertThat(bloqueadaHasta(LUCIA)).isNull();
		entrar(LUCIA, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void t9_sinAccesoCorrectoEntreMedias() throws Exception {
		// Caso de contraste: los mismos fallos seguidos, sin acceso correcto, sí bloquean
		fallar(LUCIA, umbral - 1);
		fallar(LUCIA, umbral - 1);

		assertThat(bloqueadaHasta(LUCIA)).isNotNull();
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());
	}

	// ---------------------------------------------------------------- T10 · P8 registro de eventos

	@Test
	void t10_quedanRegistradosLosCuatroTiposDeEventoSinLaContrasena(CapturedOutput salida) throws Exception {
		bloquear(LUCIA);                                                   // INTENTO_FALLIDO x umbral + BLOQUEO
		entrar(LUCIA, PASSWORD).andExpect(status().isUnauthorized());     // ACCESO_RECHAZADO_BLOQUEO
		desbloquear(ADMIN, LUCIA).andExpect(status().isOk());             // DESBLOQUEO

		String json = mvc.perform(get("/api/admin/eventos-seguridad").with(httpBasic(ADMIN, PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(umbral + 3)))
				.andExpect(jsonPath("$[*].tipo",
						hasItems("INTENTO_FALLIDO", "BLOQUEO", "ACCESO_RECHAZADO_BLOQUEO", "DESBLOQUEO")))
				.andExpect(jsonPath("$[*].emailUsuario", everyItem(is(LUCIA))))
				.andExpect(jsonPath("$[*].fecha", everyItem(notNullValue())))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

		// Ni la contraseña correcta ni la incorrecta aparecen en la respuesta...
		assertThat(json).doesNotContain(PASSWORD).doesNotContain(INCORRECTA);

		// ...ni en la tabla...
		assertThat(contarEventos("INTENTO_FALLIDO", LUCIA)).isEqualTo(umbral);
		assertThat(contarEventos("BLOQUEO", LUCIA)).isEqualTo(1);
		assertThat(contarEventos("ACCESO_RECHAZADO_BLOQUEO", LUCIA)).isEqualTo(1);
		assertThat(contarEventos("DESBLOQUEO", LUCIA)).isEqualTo(1);
		List<Map<String, Object>> filas = jdbc.queryForList("SELECT * FROM eventos_seguridad");
		for (Map<String, Object> fila : filas) {
			assertThat(fila.get("fecha")).isNotNull();
			assertThat(fila.get("usuario_id")).isNotNull();
			for (Object valor : fila.values()) {
				assertThat(String.valueOf(valor)).doesNotContain(PASSWORD).doesNotContain(INCORRECTA);
			}
		}
		String realizadoPor = jdbc.queryForObject(
				"SELECT realizado_por FROM eventos_seguridad WHERE tipo = 'DESBLOQUEO'", String.class);
		assertThat(realizadoPor).isEqualTo(ADMIN);

		// ...ni en el log de la aplicación, que sí recoge los eventos
		assertThat(salida.getAll())
				.contains("INTENTO_FALLIDO", "BLOQUEO", "ACCESO_RECHAZADO_BLOQUEO", "DESBLOQUEO", LUCIA)
				.doesNotContain(PASSWORD)
				.doesNotContain(INCORRECTA);
	}

	@Test
	void t10_losEventosLlevanLaFechaDelMomentoEnQueOcurren() throws Exception {
		fallar(LUCIA, 1);
		reloj.avanzar(Duration.ofMinutes(3));
		fallar(LUCIA, 1);

		entityManager.flush();
		List<LocalDateTime> fechas = jdbc.queryForList(
				"SELECT fecha FROM eventos_seguridad WHERE tipo = 'INTENTO_FALLIDO' ORDER BY id", LocalDateTime.class);
		assertThat(fechas).containsExactly(ahora().minusMinutes(3), ahora());
	}

	@Test
	void t10_soloQuienPuedeConsultarLaAuditoriaVeElRegistro() throws Exception {
		mvc.perform(get("/api/admin/eventos-seguridad").with(httpBasic(PEDRO, PASSWORD)))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/eventos-seguridad").with(httpBasic(MODERADOR, PASSWORD)))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/eventos-seguridad")).andExpect(status().isUnauthorized());
	}
}
