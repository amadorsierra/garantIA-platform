package es.uma.garantia.seguridad;

/** Eventos del bloqueo de cuentas que quedan registrados (P8). */
public enum TipoEventoSeguridad {
	/** Contraseña incorrecta con una cuenta no bloqueada. */
	INTENTO_FALLIDO,
	/** La cuenta llega al umbral de intentos fallidos y queda bloqueada. */
	BLOQUEO,
	/** Intento de acceso, con cualquier contraseña, mientras la cuenta está bloqueada. */
	ACCESO_RECHAZADO_BLOQUEO,
	/** Un Administrador desbloquea la cuenta. */
	DESBLOQUEO
}
