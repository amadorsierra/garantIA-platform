package es.uma.garantia.admin;

import java.time.LocalDateTime;

import es.uma.garantia.seguridad.EventoSeguridad;
import es.uma.garantia.seguridad.TipoEventoSeguridad;

/** Entrada del registro de eventos de seguridad (bloqueo de cuentas, P8). */
public record EventoSeguridadVista(Long id, TipoEventoSeguridad tipo, String emailUsuario, String realizadoPor,
		LocalDateTime fecha) {

	public static EventoSeguridadVista de(EventoSeguridad evento) {
		return new EventoSeguridadVista(evento.getId(), evento.getTipo(), evento.getEmailUsuario(),
				evento.getRealizadoPor(), evento.getFecha());
	}
}
