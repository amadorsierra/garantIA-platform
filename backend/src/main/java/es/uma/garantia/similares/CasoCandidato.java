package es.uma.garantia.similares;

import es.uma.garantia.caso.EstadoCaso;

/**
 * Lo que el modelo recibe de cada caso del foro: solo lo necesario para comparar.
 *
 * No se envía el autor, su correo, la fecha ni las respuestas: no hacen falta para
 * decidir si dos problemas se parecen y son datos de otras personas.
 * El título y la descripción llegan con los datos personales ya ocultados.
 */
public record CasoCandidato(Long id, String titulo, String categoria, EstadoCaso estado, String descripcion) {
}
