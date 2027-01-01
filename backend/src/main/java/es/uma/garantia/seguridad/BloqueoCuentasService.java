package es.uma.garantia.seguridad;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uma.garantia.usuario.Usuario;
import es.uma.garantia.usuario.UsuarioRepository;

/**
 * Bloqueo de cuentas por intentos fallidos de inicio de sesión.
 *
 * - Cuenta los intentos fallidos seguidos de cada cuenta (RF1).
 * - Al llegar a garantia.bloqueo.intentos-maximos (5 por defecto) bloquea la cuenta durante
 *   garantia.bloqueo.minutos-bloqueo (15 por defecto) (RF2).
 * - Un inicio de sesión correcto pone el contador a cero (RF4).
 *
 * Que una cuenta bloqueada no pueda entrar (RF3) lo comprueba Spring Security con
 * UsuarioDetailsService, y el desbloqueo manual (RF5) está en GestionBloqueosService.
 *
 * Como la API usa HTTP Basic sin sesión, cada petición con credenciales es un intento.
 */
@Service
public class BloqueoCuentasService {

	private static final Logger log = LoggerFactory.getLogger(BloqueoCuentasService.class);

	private final UsuarioRepository usuarios;
	private final int intentosMaximos;
	private final Duration duracionBloqueo;

	public BloqueoCuentasService(UsuarioRepository usuarios,
			@Value("${garantia.bloqueo.intentos-maximos:5}") int intentosMaximos,
			@Value("${garantia.bloqueo.minutos-bloqueo:15}") int minutosBloqueo) {
		if (intentosMaximos < 1) {
			throw new IllegalArgumentException("garantia.bloqueo.intentos-maximos debe ser 1 o más");
		}
		if (minutosBloqueo < 1) {
			throw new IllegalArgumentException("garantia.bloqueo.minutos-bloqueo debe ser 1 o más");
		}
		this.usuarios = usuarios;
		this.intentosMaximos = intentosMaximos;
		this.duracionBloqueo = Duration.ofMinutes(minutosBloqueo);
	}

	/**
	 * Anota un intento fallido (contraseña incorrecta) para la cuenta con ese correo.
	 * Si el correo no es de ninguna cuenta no hace nada: no hay cuenta que bloquear.
	 */
	@Transactional
	public void registrarIntentoFallido(String email) {
		Optional<Usuario> cuenta = usuarios.buscarParaActualizar(Usuario.normalizarEmail(email));
		if (cuenta.isEmpty()) {
			return;
		}

		Usuario usuario = cuenta.get();
		boolean bloqueada = usuario.registrarIntentoFallido(intentosMaximos, duracionBloqueo, LocalDateTime.now());
		usuarios.saveAndFlush(usuario);

		if (bloqueada) {
			log.warn("Cuenta {} bloqueada hasta {} tras {} intentos fallidos de inicio de sesión",
					usuario.getEmail(), usuario.getBloqueadaHasta(), usuario.getIntentosFallidos());
		}
	}

	/**
	 * Un inicio de sesión correcto pone a cero el contador de la cuenta.
	 * Solo escribe en la base de datos si había algo que poner a cero, porque se llama en cada petición.
	 */
	@Transactional
	public void registrarInicioCorrecto(String email) {
		Optional<Usuario> cuenta = usuarios.findByEmail(Usuario.normalizarEmail(email));
		if (cuenta.isEmpty() || !cuenta.get().tieneIntentosFallidosOBloqueo()) {
			return;
		}

		Usuario usuario = cuenta.get();
		usuario.registrarInicioCorrecto();
		usuarios.saveAndFlush(usuario);
	}

	public int getIntentosMaximos() {
		return intentosMaximos;
	}

	public Duration getDuracionBloqueo() {
		return duracionBloqueo;
	}
}
