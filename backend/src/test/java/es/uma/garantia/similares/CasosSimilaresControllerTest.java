package es.uma.garantia.similares;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import es.uma.garantia.PruebaIntegracion;
import es.uma.garantia.ia.ErrorServicioIa;
import es.uma.garantia.ia.ErrorServicioIa.Motivo;
import es.uma.garantia.ia.ProveedorIa;

/**
 * POST /api/casos/similares con la aplicación completa y la IA simulada (P11).
 * La IA se sustituye por un mock: estas pruebas se ejecutan en el CI, sin clave y sin coste.
 */
class CasosSimilaresControllerTest extends PruebaIntegracion {

	private static final String AFECTADA = "lucia@correo.es";
	private static final String AYUDANTE = "pablo@correo.es";
	private static final String PROBLEMA = "{\"descripcion\": \"Mi portátil no enciende a los 10 meses de comprarlo\"}";

	@MockitoBean
	private ProveedorIa proveedor;

	private Long idPortatil;

	@BeforeEach
	void prepararDatos() throws Exception {
		registrar("lucia", AFECTADA);
		registrarConRol("pablo", AYUDANTE, "USUARIO_AYUDANTE");
		jdbc.update("""
				INSERT INTO casos (titulo, descripcion, autor_id, fecha_publicacion, categoria, estado)
				VALUES ('Portátil que no enciende', 'No enciende a los 8 meses', ?, NOW(), 'Electrónica', 'ABIERTO')
				""", idDe(AFECTADA));
		idPortatil = jdbc.queryForObject("SELECT id FROM casos WHERE titulo = 'Portátil que no enciende'", Long.class);
	}

	private ResultActions buscar(String email, String json) throws Exception {
		return mvc.perform(post("/api/casos/similares")
				.with(httpBasic(email, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	@Test
	void devuelveLosCasosParecidosConElMotivo() throws Exception {
		when(proveedor.completar(any()))
				.thenReturn("{\"similares\": [{\"id\": " + idPortatil + ", \"motivo\": \"Mismo producto y avería\"}]}");

		buscar(AFECTADA, PROBLEMA)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.generadoConIa").value(true))
				.andExpect(jsonPath("$.casos", hasSize(1)))
				.andExpect(jsonPath("$.casos[0].id").value(idPortatil))
				.andExpect(jsonPath("$.casos[0].titulo").value("Portátil que no enciende"))
				.andExpect(jsonPath("$.casos[0].estado").value("ABIERTO"))
				.andExpect(jsonPath("$.casos[0].motivo").value("Mismo producto y avería"));
	}

	@Test
	void siLaIaFallaRespondeIgualmenteSinIa() throws Exception {
		when(proveedor.completar(any())).thenThrow(new ErrorServicioIa(Motivo.SERVICIO_NO_DISPONIBLE, "HTTP 503"));

		buscar(AFECTADA, PROBLEMA)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.generadoConIa").value(false))
				.andExpect(jsonPath("$.aviso").value(CasosSimilaresService.AVISO_SIN_IA))
				.andExpect(jsonPath("$.casos[0].id").value(idPortatil));
	}

	@Test
	void unaDescripcionDemasiadoCortaDevuelve400SinLlamarALaIa() throws Exception {
		buscar(AFECTADA, "{\"descripcion\": \"No va\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.descripcion").value("La descripción debe tener entre 20 y 2000 caracteres"));
		verify(proveedor, never()).completar(any());
	}

	@Test
	void sinDescripcionDevuelve400() throws Exception {
		buscar(AFECTADA, "{\"categoria\": \"Electrónica\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.descripcion").value("Describe tu problema"));
	}

	@Test
	void unCuerpoQueNoEsJsonDevuelve400() throws Exception {
		buscar(AFECTADA, "esto no es json")
				.andExpect(status().isBadRequest());
	}

	@Test
	void sinSesionDevuelve401() throws Exception {
		mvc.perform(post("/api/casos/similares")
				.contentType(MediaType.APPLICATION_JSON)
				.content(PROBLEMA))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void quienNoPuedePublicarCasosNoPuedeUsarlo() throws Exception {
		buscar(AYUDANTE, PROBLEMA)
				.andExpect(status().isForbidden());
		verify(proveedor, never()).completar(any());
	}
}
