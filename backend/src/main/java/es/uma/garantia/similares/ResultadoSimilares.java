package es.uma.garantia.similares;

import java.util.List;

import es.uma.garantia.caso.EstadoCaso;

/**
 * Respuesta de POST /api/casos/similares.
 *
 * @param casos           como máximo 3, del más al menos parecido
 * @param generadoConIa   true si los ha elegido el modelo; false si se ha usado la alternativa sin IA
 * @param datosOcultados  cuántos datos personales se quitaron de la descripción antes de enviarla
 * @param aviso           explicación para el usuario cuando no se ha podido usar la IA (o null)
 */
public record ResultadoSimilares(List<CasoSimilar> casos, boolean generadoConIa, int datosOcultados, String aviso) {

	/**
	 * Un caso parecido.
	 *
	 * @param motivo por qué se parece, en una frase. Solo lo da la IA; en la alternativa sin IA es null.
	 */
	public record CasoSimilar(Long id, String titulo, String categoria, EstadoCaso estado, String motivo) {
	}
}
