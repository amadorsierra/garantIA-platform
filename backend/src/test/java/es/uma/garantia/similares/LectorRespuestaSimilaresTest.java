package es.uma.garantia.similares;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uma.garantia.ia.ErrorServicioIa;
import es.uma.garantia.ia.ErrorServicioIa.Motivo;
import es.uma.garantia.similares.LectorRespuestaSimilares.Sugerencia;
import tools.jackson.databind.json.JsonMapper;

/** Validación del contenido generado por el modelo (P11, actividades 3 y 5). */
class LectorRespuestaSimilaresTest {

	private static final Set<Long> IDS = Set.of(1L, 2L, 3L, 4L, 5L, 6L);

	private final LectorRespuestaSimilares lector = new LectorRespuestaSimilares(JsonMapper.builder().build());

	@Test
	void leeLasSugerenciasEnOrden() {
		List<Sugerencia> sugerencias = lector.leer("""
				{"similares": [{"id": 1, "motivo": "Mismo portátil"}, {"id": 3, "motivo": "También electrónica"}]}
				""", IDS);

		assertThat(sugerencias).containsExactly(new Sugerencia(1L, "Mismo portátil"), new Sugerencia(3L, "También electrónica"));
	}

	@Test
	void unaListaVaciaEsUnaRespuestaValida() {
		assertThat(lector.leer("{\"similares\": []}", IDS)).isEmpty();
	}

	@Test
	void descartaLosCasosInventados() {
		List<Sugerencia> sugerencias = lector.leer("""
				{"similares": [{"id": 99, "motivo": "No existe"}, {"id": 2, "motivo": "Sí existe"}]}
				""", IDS);

		assertThat(sugerencias).extracting(Sugerencia::id).containsExactly(2L);
	}

	@Test
	void quitaRepetidosYSeQuedaConTresComoMaximo() {
		List<Sugerencia> sugerencias = lector.leer("""
				{"similares": [{"id": 1}, {"id": 1}, {"id": 2}, {"id": 3}, {"id": 4}]}
				""", IDS);

		assertThat(sugerencias).extracting(Sugerencia::id).containsExactly(1L, 2L, 3L);
	}

	@Test
	void aceptaElJsonDentroDeUnBloqueDeCodigo() {
		List<Sugerencia> sugerencias = lector.leer("```json\n{\"similares\": [{\"id\": 5, \"motivo\": \"Cafetera\"}]}\n```", IDS);

		assertThat(sugerencias).containsExactly(new Sugerencia(5L, "Cafetera"));
	}

	@Test
	void recortaLosMotivosDemasiadoLargos() {
		String largo = "palabra ".repeat(60);
		Sugerencia sugerencia = lector.leer("{\"similares\": [{\"id\": 1, \"motivo\": \"" + largo + "\"}]}", IDS).get(0);

		assertThat(sugerencia.motivo()).hasSizeLessThanOrEqualTo(LectorRespuestaSimilares.LONGITUD_MAXIMA_MOTIVO);
	}

	@Test
	void ignoraLosCamposQueNoConoce() {
		List<Sugerencia> sugerencias = lector.leer("""
				{"similares": [{"id": 1, "motivo": "Igual", "confianza": 0.9}], "comentario": "extra"}
				""", IDS);

		assertThat(sugerencias).containsExactly(new Sugerencia(1L, "Igual"));
	}

	@ParameterizedTest(name = "formato inesperado: {0}")
	@ValueSource(strings = {
			"Los casos parecidos son el 1 y el 3.",
			"{\"casos\": [1, 3]}",
			"[{\"id\": 1}]",
			"{\"similares\": \"1, 3\"}",
			"",
			"   "
	})
	void rechazaLoQueNoTieneElFormatoPedido(String salida) {
		assertThatThrownBy(() -> lector.leer(salida, IDS))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}
}
