package es.uma.garantia.ia;

/**
 * Servicio externo de IA que completa un texto (P11).
 *
 * Es una interfaz para no atar la aplicación a un proveedor concreto (decisión del
 * plan de apertura, P9): hoy la implementa ClienteDeepSeek, y en las pruebas se sustituye
 * por una versión simulada que no necesita clave ni conexión.
 */
public interface ProveedorIa {

	/**
	 * Envía la petición y devuelve el texto generado por el modelo.
	 *
	 * @throws ErrorServicioIa si no se obtiene un texto utilizable: sin clave, sin conexión,
	 *         error HTTP, tiempo agotado o respuesta con una estructura inesperada.
	 */
	String completar(PeticionIa peticion);
}
