package es.uma.garantia.usuario;

import java.time.Duration;
import java.time.LocalDateTime;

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
 */
@Entity
@Table(name = "usuarios")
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

	/** Intentos fallidos de inicio de sesión seguidos desde el último inicio de sesión correcto. */
	@Column(name = "intentos_fallidos", nullable = false)
	private int intentosFallidos;

	/** Hasta cuándo está bloqueada la cuenta. Si es null o ya ha pasado, no está bloqueada. */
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

	/** La cuenta está bloqueada si el bloqueo todavía no ha terminado en el momento indicado. */
	public boolean estaBloqueada(LocalDateTime ahora) {
		return bloqueadaHasta != null && ahora.isBefore(bloqueadaHasta);
	}

	/**
	 * Anota un intento fallido de inicio de sesión. Al llegar a intentosMaximos
	 * seguidos, la cuenta queda bloqueada durante duracionBloqueo.
	 *
	 * Si la cuenta estuvo bloqueada y el bloqueo ya terminó, se empieza a contar de cero:
	 * después de un bloqueo se vuelven a tener todos los intentos.
	 *
	 * @return true si con este intento la cuenta queda bloqueada
	 */
	public boolean registrarIntentoFallido(int intentosMaximos, Duration duracionBloqueo, LocalDateTime ahora) {
		if (bloqueadaHasta != null && !estaBloqueada(ahora)) {
			bloqueadaHasta = null;
			intentosFallidos = 0;
		}

		intentosFallidos++;
		if (intentosFallidos >= intentosMaximos) {
			bloqueadaHasta = ahora.plus(duracionBloqueo);
			return true;
		}
		return false;
	}

	/** Un inicio de sesión correcto pone el contador a cero y borra el bloqueo ya terminado. */
	public void registrarInicioCorrecto() {
		intentosFallidos = 0;
		bloqueadaHasta = null;
	}

	/** Desbloqueo manual por un administrador: quita el bloqueo y pone el contador a cero. */
	public void desbloquear() {
		intentosFallidos = 0;
		bloqueadaHasta = null;
	}

	/** Si no hay nada que poner a cero, no hace falta escribir en la base de datos. */
	public boolean tieneIntentosFallidosOBloqueo() {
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
