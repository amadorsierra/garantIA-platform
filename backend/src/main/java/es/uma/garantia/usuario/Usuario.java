package es.uma.garantia.usuario;

import java.time.Duration;
import java.time.LocalDateTime;

import org.hibernate.annotations.DynamicUpdate;

import es.uma.garantia.seguridad.Rol;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Cuenta de usuario (HU-01). Campos definidos en docs/hu-01/T1-datos-registro.md.
 *
 * Incluye el estado del bloqueo por intentos fallidos (patrón Account Lockout).
 *
 * Con DynamicUpdate, al guardar solo se escriben las columnas que han cambiado. Así, por ejemplo,
 * un cambio de rol hecho a la vez que un intento fallido no sobrescribe el contador ni el bloqueo
 * con valores antiguos.
 */
@Entity
@Table(name = "usuarios")
@DynamicUpdate
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "nombre_usuario", nullable = false, length = 30)
	private String nombreUsuario;

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Rol rol;

	@Column(name = "fecha_registro", nullable = false)
	private LocalDateTime fechaRegistro;

	/** Intentos fallidos consecutivos de inicio de sesión (P1). */
	@Column(name = "intentos_fallidos", nullable = false)
	private int intentosFallidos;

	/** Fin del bloqueo (P2). Null si la cuenta no se ha bloqueado desde el último reinicio. */
	@Column(name = "bloqueada_hasta")
	private LocalDateTime bloqueadaHasta;

	protected Usuario() {
		// Para JPA
	}

	/**
	 * Crea una cuenta nueva con el rol por defecto.
	 * Recibe la contraseña ya cifrada: esta clase nunca ve la contraseña en claro.
	 */
	public Usuario(String nombreUsuario, String email, String passwordHash) {
		this.nombreUsuario = nombreUsuario.trim();
		this.email = normalizarEmail(email);
		this.passwordHash = passwordHash;
		this.rol = Rol.POR_DEFECTO;
		this.fechaRegistro = LocalDateTime.now();
	}

	/** Los correos se guardan y se comparan siempre en minúsculas y sin espacios. */
	public static String normalizarEmail(String email) {
		return email.trim().toLowerCase();
	}

	public void cambiarRol(Rol nuevoRol) {
		this.rol = nuevoRol;
	}

	/**
	 * La cuenta está bloqueada hasta el instante bloqueadaHasta, sin incluirlo:
	 * en ese momento el bloqueo ya ha expirado (P5).
	 */
	public boolean estaBloqueada(LocalDateTime ahora) {
		return bloqueadaHasta != null && ahora.isBefore(bloqueadaHasta);
	}

	/**
	 * Anota un intento fallido (P1) y bloquea la cuenta durante la duración indicada
	 * al llegar al umbral de intentos consecutivos (P2).
	 *
	 * No se puede llamar con la cuenta bloqueada: los intentos durante el bloqueo no cuentan
	 * ni lo alargan, para que el bloqueo siempre termine (SC4).
	 *
	 * @return true si este intento ha bloqueado la cuenta
	 */
	public boolean anotarIntentoFallido(LocalDateTime ahora, int umbralIntentos, Duration duracionBloqueo) {
		if (estaBloqueada(ahora)) {
			throw new IllegalStateException("La cuenta está bloqueada: el intento no se cuenta");
		}
		if (bloqueadaHasta != null) {
			// El bloqueo anterior ya ha expirado: la cuenta vuelve a tener todos sus intentos (P5)
			reiniciarBloqueo();
		}

		intentosFallidos++;
		if (intentosFallidos >= umbralIntentos) {
			bloqueadaHasta = ahora.plus(duracionBloqueo);
			return true;
		}
		return false;
	}

	/**
	 * Pone el contador de intentos fallidos a cero y quita el bloqueo, si lo hay.
	 * Se usa tras un acceso correcto (P7) y en el desbloqueo por un Administrador (P6).
	 */
	public void reiniciarBloqueo() {
		this.intentosFallidos = 0;
		this.bloqueadaHasta = null;
	}

	/** Indica si hay algo que reiniciar (para no escribir en la base de datos sin necesidad). */
	public boolean tieneIntentosFallidos() {
		return intentosFallidos > 0 || bloqueadaHasta != null;
	}

	public Long getId() {
		return id;
	}

	public String getNombreUsuario() {
		return nombreUsuario;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public Rol getRol() {
		return rol;
	}

	public LocalDateTime getFechaRegistro() {
		return fechaRegistro;
	}

	public int getIntentosFallidos() {
		return intentosFallidos;
	}

	public LocalDateTime getBloqueadaHasta() {
		return bloqueadaHasta;
	}
}
