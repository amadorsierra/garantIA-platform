package es.uma.garantia.seguridad;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoSeguridadRepository extends JpaRepository<EventoSeguridad, Long> {

	/** Registro completo, del evento más reciente al más antiguo. */
	List<EventoSeguridad> findAllByOrderByFechaDescIdDesc();
}
