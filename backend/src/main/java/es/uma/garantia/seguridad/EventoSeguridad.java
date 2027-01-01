package es.uma.garantia.seguridad;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entrada del registro de eventos de seguridad del bloqueo de cuentas (P8).
 *
 * Guarda la fecha, la cuenta y el tipo de evento. No tiene ningún campo para la contraseña:
 * así es imposible registrarla por error.
 */
@Entity
@Table(name = "eventos_seguridad")
public class EventoSeguridad {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private TipoEventoSeguridad tipo;

	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;

	@Column(name = "email_usuario", nullable = false, length = 254)
	private String emailUsuario;

	/** Correo del Administrador que desbloquea. Null en los eventos que provoca el propio sistema. */
	@Column(name = "realizado_por", length = 254)
	private String realizadoPor;

	@Column(nullable = false)
	private LocalDateTime fecha;

	protected EventoSeguridad() {
		// Para JPA
	}

	public EventoSeguridad(TipoEventoSeguridad tipo, Long usuarioId, String emailUsuario, String realizadoPor,
			LocalDateTime fecha) {
		this.tipo = tipo;
		this.usuarioId = usuarioId;
		this.emailUsuario = emailUsuario;
		this.realizadoPor = realizadoPor;
		this.fecha = fecha;
	}

	public Long getId() {
		return id;
	}

	public TipoEventoSeguridad getTipo() {
		return tipo;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getEmailUsuario() {
		return emailUsuario;
	}

	public String getRealizadoPor() {
		return realizadoPor;
	}

	public LocalDateTime getFecha() {
		return fecha;
	}
}
