package es.uma.garantia.usuario;

import java.time.LocalDateTime;
import java.util.List;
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
	 * Lee la cuenta bloqueando su fila hasta el final de la transacción (SELECT ... FOR UPDATE).
	 * Así varias peticiones a la vez con la misma cuenta no pierden intentos fallidos al contarlos.
	 * El correo debe venir normalizado.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Usuario u where u.email = :email")
	Optional<Usuario> buscarParaActualizar(@Param("email") String email);

	/** Cuentas bloqueadas en este momento, ordenadas por correo. */
	List<Usuario> findByBloqueadaHastaAfterOrderByEmail(LocalDateTime ahora);
}
