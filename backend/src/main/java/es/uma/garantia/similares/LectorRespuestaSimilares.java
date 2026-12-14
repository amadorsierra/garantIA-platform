package es.uma.garantia.similares;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import es.uma.garantia.ia.ErrorServicioIa;
import es.uma.garantia.ia.ErrorServicioIa.Motivo;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Valida lo que devuelve el modelo antes de usarlo (P11, actividades 3 y 5).
 *
 * Que la llamada HTTP vaya bien no significa que el contenido sirva. Aquí se comprueba:
 * - que sea un JSON con la forma {"similares": [{"id": ..., "motivo": ...}]};
 * - que cada id sea uno de los casos enviados (se descartan los inventados);
 * - que no haya repetidos y que no pasen de 3;
 * - que el motivo no sea más largo de la cuenta.
 */
public class LectorRespuestaSimilares {

	private static final Logger log = LoggerFactory.getLogger(LectorRespuestaSimilares.class);

	public static final int MAXIMO_SUGERENCIAS = 3;
	static final int LONGITUD_MAXIMA_MOTIVO = 200;

	private final JsonMapper json;

	public LectorRespuestaSimilares(JsonMapper json) {
		this.json = json;
	}

	/** Una sugerencia ya validada: un caso que existe y el motivo (puede ser null). */
	public record Sugerencia(Long id, String motivo) {
	}

	/**
	 * @param salida     texto generado por el modelo
	 * @param idsValidos ids de los casos que se le enviaron
	 * @throws ErrorServicioIa con motivo RESPUESTA_INESPERADA si el texto no tiene el formato pedido
	 */
	public List<Sugerencia> leer(String salida, Set<Long> idsValidos) {
		SalidaModelo modelo = convertir(quitarBloqueDeCodigo(salida));
		if (modelo.similares() == null) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA, "La respuesta del modelo no tiene la lista \"similares\"");
		}

		Set<Long> vistos = new LinkedHashSet<>();
		List<Sugerencia> sugerencias = new ArrayList<>();
		int inventados = 0;
		for (SugerenciaModelo sugerencia : modelo.similares()) {
			if (sugerencia == null || sugerencia.id() == null) {
				continue;
			}
			if (!idsValidos.contains(sugerencia.id())) {
				inventados++;
				continue;
			}
			if (vistos.add(sugerencia.id()) && sugerencias.size() < MAXIMO_SUGERENCIAS) {
				sugerencias.add(new Sugerencia(sugerencia.id(), limpiarMotivo(sugerencia.motivo())));
			}
		}
		if (inventados > 0) {
			log.warn("El modelo sugirió {} casos que no estaban en la lista; se han descartado", inventados);
		}
		return sugerencias;
	}

	private SalidaModelo convertir(String texto) {
		try {
			SalidaModelo modelo = json.readValue(texto, SalidaModelo.class);
			if (modelo == null) {
				throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA, "La respuesta del modelo está vacía");
			}
			return modelo;
		} catch (JacksonException e) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA, "La respuesta del modelo no es el JSON esperado", e);
		}
	}

	/** Algunos modelos envuelven el JSON en ```json ... ``` aunque se les pida que no. */
	static String quitarBloqueDeCodigo(String texto) {
		String limpio = texto == null ? "" : texto.strip();
		if (limpio.startsWith("```")) {
			int saltoDeLinea = limpio.indexOf('\n');
			limpio = saltoDeLinea < 0 ? "" : limpio.substring(saltoDeLinea + 1);
			if (limpio.endsWith("```")) {
				limpio = limpio.substring(0, limpio.length() - 3);
			}
		}
		return limpio.strip();
	}

	private static String limpiarMotivo(String motivo) {
		if (motivo == null || motivo.isBlank()) {
			return null;
		}
		String limpio = motivo.strip();
		if (limpio.length() > LONGITUD_MAXIMA_MOTIVO) {
			limpio = limpio.substring(0, LONGITUD_MAXIMA_MOTIVO - 1) + "…";
		}
		return limpio;
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SalidaModelo(List<SugerenciaModelo> similares) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record SugerenciaModelo(Long id, String motivo) {
	}
}
