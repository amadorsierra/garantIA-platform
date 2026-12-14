package es.uma.garantia.similares;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import es.uma.garantia.caso.Caso;
import es.uma.garantia.caso.CasoRepository;
import es.uma.garantia.ia.ErrorServicioIa;
import es.uma.garantia.ia.PeticionIa;
import es.uma.garantia.ia.PropiedadesIa;
import es.uma.garantia.ia.ProveedorIa;
import es.uma.garantia.privacidad.OcultadorDatosSensibles;
import es.uma.garantia.privacidad.OcultadorDatosSensibles.TextoOculto;
import es.uma.garantia.similares.LectorRespuestaSimilares.Sugerencia;
import es.uma.garantia.similares.ResultadoSimilares.CasoSimilar;
import tools.jackson.databind.json.JsonMapper;

/**
 * Busca los casos del foro más parecidos al problema de un usuario (P11, HU-05/HU-18).
 *
 * 1. Quita los datos personales de la descripción (detector de HU-08).
 * 2. Recupera de la base de datos los casos candidatos, también sin datos personales.
 * 3. Pide al modelo que elija como máximo 3 y diga por qué.
 * 4. Valida la respuesta: solo se aceptan ids de los casos enviados.
 * 5. Si la IA falla, usa la alternativa por palabras en común.
 *
 * No es @Transactional a propósito: la llamada a la IA puede tardar segundos y no debe
 * tener ocupada una conexión a la base de datos mientras tanto.
 */
@Service
public class CasosSimilaresService {

	private static final Logger log = LoggerFactory.getLogger(CasosSimilaresService.class);

	/** Casos más recientes que se envían como contexto: acota el tamaño del prompt y el coste. */
	static final int MAXIMO_CANDIDATOS = 30;
	/** Lo que se envía de cada descripción: suficiente para comparar. */
	static final int LONGITUD_MAXIMA_DESCRIPCION = 400;

	static final String AVISO_SIN_CASOS = "Todavía no hay casos publicados con los que comparar.";
	static final String AVISO_SIN_IA = "El asistente de IA no está disponible ahora mismo. "
			+ "Te mostramos casos que comparten palabras con tu descripción.";

	private final CasoRepository casos;
	private final ProveedorIa proveedor;
	private final OcultadorDatosSensibles ocultador;
	private final PropiedadesIa propiedades;
	private final JsonMapper json;
	private final LectorRespuestaSimilares lector;

	public CasosSimilaresService(CasoRepository casos, ProveedorIa proveedor, OcultadorDatosSensibles ocultador,
			PropiedadesIa propiedades, JsonMapper json) {
		this.casos = casos;
		this.proveedor = proveedor;
		this.ocultador = ocultador;
		this.propiedades = propiedades;
		this.json = json;
		this.lector = new LectorRespuestaSimilares(json);
	}

	public ResultadoSimilares buscar(BusquedaSimilaresRequest peticion) {
		TextoOculto problema = ocultador.ocultar(peticion.descripcion().strip());
		String categoria = peticion.categoria() == null || peticion.categoria().isBlank() ? null : peticion.categoria().strip();

		List<CasoCandidato> candidatos = cargarCandidatos();
		if (candidatos.isEmpty()) {
			return new ResultadoSimilares(List.of(), false, problema.datosOcultados(), AVISO_SIN_CASOS);
		}

		Map<Long, CasoCandidato> porId = new LinkedHashMap<>();
		candidatos.forEach(candidato -> porId.put(candidato.id(), candidato));

		try {
			PeticionIa peticionIa = PromptsCasosSimilares.construir(propiedades.versionPrompt(), problema.texto(),
					categoria, candidatos, json);
			String salida = proveedor.completar(peticionIa);
			List<CasoSimilar> similares = new ArrayList<>();
			for (Sugerencia sugerencia : lector.leer(salida, porId.keySet())) {
				CasoCandidato caso = porId.get(sugerencia.id());
				similares.add(new CasoSimilar(caso.id(), caso.titulo(), caso.categoria(), caso.estado(), sugerencia.motivo()));
			}
			return new ResultadoSimilares(similares, true, problema.datosOcultados(), null);
		} catch (ErrorServicioIa e) {
			log.warn("Casos similares sin IA ({}): {}", e.getMotivo(), e.getMessage());
			return alternativa(problema, categoria, candidatos);
		}
	}

	private ResultadoSimilares alternativa(TextoOculto problema, String categoria, List<CasoCandidato> candidatos) {
		List<CasoSimilar> similares = new ArrayList<>();
		for (CasoCandidato caso : AlternativaSinIa.elegir(problema.texto(), categoria, candidatos)) {
			similares.add(new CasoSimilar(caso.id(), caso.titulo(), caso.categoria(), caso.estado(), null));
		}
		return new ResultadoSimilares(similares, false, problema.datosOcultados(), AVISO_SIN_IA);
	}

	/** Los casos más recientes, con solo los campos necesarios y sin datos personales. */
	private List<CasoCandidato> cargarCandidatos() {
		PageRequest pagina = PageRequest.of(0, MAXIMO_CANDIDATOS, Sort.by(Sort.Direction.DESC, "fechaPublicacion"));
		List<CasoCandidato> candidatos = new ArrayList<>();
		for (Caso caso : casos.findAll(pagina).getContent()) {
			candidatos.add(new CasoCandidato(caso.getId(), ocultador.ocultar(caso.getTitulo()).texto(),
					caso.getCategoria(), caso.getEstado(), recortar(ocultador.ocultar(caso.getDescripcion()).texto())));
		}
		return candidatos;
	}

	private static String recortar(String texto) {
		if (texto.length() <= LONGITUD_MAXIMA_DESCRIPCION) {
			return texto;
		}
		return texto.substring(0, LONGITUD_MAXIMA_DESCRIPCION - 1) + "…";
	}
}
