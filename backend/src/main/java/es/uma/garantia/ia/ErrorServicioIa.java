package es.uma.garantia.ia;

/**
 * No se ha podido obtener una respuesta utilizable del servicio de IA.
 *
 * Distingue el fallo de comunicación (HTTP, conexión, tiempo) del fallo de contenido
 * (la petición fue bien, pero lo que devolvió el modelo no sirve).
 */
public class ErrorServicioIa extends RuntimeException {

	public enum Motivo {
		/** No hay clave configurada (DEEPSEEK_API_KEY vacía). No se llega a hacer la petición. */
		NO_CONFIGURADO,
		/** No se pudo conectar con el servicio. */
		SIN_CONEXION,
		/** El servicio no respondió a tiempo. */
		TIEMPO_AGOTADO,
		/** HTTP 401: la clave no es válida. */
		CLAVE_NO_VALIDA,
		/** HTTP 402: la cuenta no tiene saldo. */
		SIN_SALDO,
		/** HTTP 429: demasiadas peticiones a la vez. */
		LIMITE_PETICIONES,
		/** HTTP 400 o 422: la petición que hemos construido no es válida. Es un fallo nuestro. */
		PETICION_NO_VALIDA,
		/** HTTP 5xx: fallo o sobrecarga del servicio. */
		SERVICIO_NO_DISPONIBLE,
		/** HTTP 200, pero el cuerpo está vacío, no es JSON o no tiene la estructura esperada. */
		RESPUESTA_INESPERADA,
		/** HTTP 200, pero el modelo se quedó sin tokens y la respuesta está cortada. */
		RESPUESTA_INCOMPLETA,
		/** HTTP 200, pero el filtro de contenido del servicio bloqueó la respuesta. */
		CONTENIDO_FILTRADO
	}

	private final Motivo motivo;

	public ErrorServicioIa(Motivo motivo, String mensaje) {
		super(mensaje);
		this.motivo = motivo;
	}

	public ErrorServicioIa(Motivo motivo, String mensaje, Throwable causa) {
		super(mensaje, causa);
		this.motivo = motivo;
	}

	public Motivo getMotivo() {
		return motivo;
	}
}
