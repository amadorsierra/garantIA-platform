package es.uma.garantia.ia;

/**
 * Lo que se envía al modelo.
 *
 * @param instrucciones parte estable: rol, objetivo, reglas y formato (mensaje "system")
 * @param contenido     contexto de esta petición: el problema del usuario y los casos (mensaje "user")
 * @param salidaJson    si se pide al servicio que garantice una respuesta en JSON
 */
public record PeticionIa(String instrucciones, String contenido, boolean salidaJson) {

	/** El contenido lleva textos de usuarios: no se muestra en los logs. */
	@Override
	public String toString() {
		return "PeticionIa[instrucciones=" + longitud(instrucciones) + " caracteres, contenido="
				+ longitud(contenido) + " caracteres, salidaJson=" + salidaJson + "]";
	}

	private static int longitud(String texto) {
		return texto == null ? 0 : texto.length();
	}
}
