package es.uma.garantia.seguridad;

import java.time.Clock;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import es.uma.garantia.usuario.Usuario;

/**
 * Registra los eventos del bloqueo de cuentas (P8): en la tabla eventos_seguridad, para que
 * el Administrador pueda consultarlos, y en el log de la aplicación.
 *
 * Solo recibe la cuenta y el tipo de evento, nunca la contraseña (SC6).
 */
@Component
public class RegistroEventosSeguridad {

	private static final Logger log = LoggerFactory.getLogger(RegistroEventosSeguridad.class);

	private final EventoSeguridadRepository eventos;
	private final Clock reloj;

	public RegistroEventosSeguridad(EventoSeguridadRepository eventos, Clock reloj) {
		this.eventos = eventos;
		this.reloj = reloj;
	}

	/** Evento que provoca el propio sistema al autenticar. */
	public void registrar(TipoEventoSeguridad tipo, Usuario cuenta) {
		registrar(tipo, cuenta, null);
	}

	/** Evento que hace un Administrador (realizadoPor = su correo). */
	public void registrar(TipoEventoSeguridad tipo, Usuario cuenta, String realizadoPor) {
		LocalDateTime fecha = LocalDateTime.now(reloj);
		eventos.save(new EventoSeguridad(tipo, cuenta.getId(), cuenta.getEmail(), realizadoPor, fecha));

		if (realizadoPor == null) {
			log.warn("Evento de seguridad {} · cuenta {} · fecha {}", tipo, cuenta.getEmail(), fecha);
		} else {
			log.warn("Evento de seguridad {} · cuenta {} · realizado por {} · fecha {}", tipo, cuenta.getEmail(),
					realizadoPor, fecha);
		}
	}
}
