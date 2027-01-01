package es.uma.garantia.usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	/** El correo debe venir normalizado (ver Usuario.normalizarEmail). */
	Optional<Usuario> findByEmail(String email);

	/** El correo debe venir normalizado (ver Usuario.normalizarEmail). */
	boolean existsByEmail(String email);

	/**
	 * Como findByEmail, pero bloquea la fila (SELECT ... FOR UPDATE) hasta el final de la transacción.
	 * Así dos intentos fallidos a la vez no leen el mismo contador y no se pierde ninguno.
	 * El correo debe venir normalizado (ver Usuario.normalizarEmail).
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT u FROM Usuario u WHERE u.email = :email")
	Optional<Usuario> buscarParaActualizar(@Param("email") String email);
}
