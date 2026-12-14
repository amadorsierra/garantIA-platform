package es.uma.garantia.similares;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * POST /api/casos/similares · Casos del foro parecidos al problema del usuario (P11).
 *
 * Requiere el permiso CASOS_PUBLICAR (ver SecurityConfig): lo usa quien tiene un problema
 * y está a punto de contarlo. Además, así se limita quién genera coste en el servicio de IA.
 * La descripción no se guarda.
 */
@RestController
public class CasosSimilaresController {

	private final CasosSimilaresService servicio;

	public CasosSimilaresController(CasosSimilaresService servicio) {
		this.servicio = servicio;
	}

	@PostMapping("/api/casos/similares")
	public ResultadoSimilares buscar(@Valid @RequestBody BusquedaSimilaresRequest peticion) {
		return servicio.buscar(peticion);
	}
}
