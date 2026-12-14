package es.uma.garantia.similares;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import es.uma.garantia.caso.EstadoCaso;

/**
 * Búsqueda de casos parecidos sin IA, por palabras en común (P11, actividad 5).
 *
 * Se usa cuando el servicio de IA no está disponible o su respuesta no sirve, para que
 * la funcionalidad no desaparezca: es peor, pero el usuario sigue recibiendo algo útil.
 */
final class AlternativaSinIa {

	/** Palabras frecuentes que no dicen nada del problema. */
	private static final Set<String> VACIAS = Set.of(
			"para", "pero", "como", "porque", "desde", "hace", "esta", "este", "esto", "estaba", "tiene",
			"tengo", "tenia", "dice", "dicen", "cuando", "donde", "sobre", "entre", "hasta", "todo", "toda",
			"muy", "mas", "sin", "con", "que", "los", "las", "una", "uno", "unos", "unas", "del", "por", "mis",
			"mucho", "poco", "ahora", "solo", "despues", "antes", "otra", "otro", "ellos", "ella", "nada",
			"compre", "compra", "producto", "garantia", "tienda");

	private AlternativaSinIa() {
	}

	/**
	 * Devuelve como máximo 3 candidatos que comparten alguna palabra con el problema.
	 * Si el usuario indicó categoría, los de esa categoría suman un punto más.
	 * A igual puntuación van antes los RESUELTOS y, después, los más recientes (orden de entrada).
	 */
	static List<CasoCandidato> elegir(String problema, String categoria, List<CasoCandidato> candidatos) {
		Set<String> palabrasProblema = palabras(problema);
		List<Puntuado> puntuados = new ArrayList<>();
		for (int i = 0; i < candidatos.size(); i++) {
			CasoCandidato candidato = candidatos.get(i);
			Set<String> comunes = palabras(candidato.titulo() + " " + candidato.descripcion());
			comunes.retainAll(palabrasProblema);
			int puntos = comunes.size();
			if (puntos > 0 && categoria != null && categoria.equalsIgnoreCase(candidato.categoria())) {
				puntos++;
			}
			if (puntos > 0) {
				puntuados.add(new Puntuado(candidato, puntos, i));
			}
		}
		puntuados.sort(Comparator.comparingInt(Puntuado::puntos).reversed()
				.thenComparing(p -> p.candidato().estado() != EstadoCaso.RESUELTO)
				.thenComparingInt(Puntuado::posicion));

		List<CasoCandidato> elegidos = new ArrayList<>();
		for (Puntuado puntuado : puntuados) {
			if (elegidos.size() == LectorRespuestaSimilares.MAXIMO_SUGERENCIAS) {
				break;
			}
			elegidos.add(puntuado.candidato());
		}
		return elegidos;
	}

	/** Palabras de 4 letras o más, en minúscula y sin tildes, quitando las vacías. */
	static Set<String> palabras(String texto) {
		Set<String> palabras = new HashSet<>();
		if (texto == null) {
			return palabras;
		}
		String normalizado = Normalizer.normalize(texto.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		for (String palabra : normalizado.split("[^a-z0-9ñ]+")) {
			if (palabra.length() >= 4 && !VACIAS.contains(palabra)) {
				palabras.add(palabra);
			}
		}
		return palabras;
	}

	private record Puntuado(CasoCandidato candidato, int puntos, int posicion) {
	}
}
