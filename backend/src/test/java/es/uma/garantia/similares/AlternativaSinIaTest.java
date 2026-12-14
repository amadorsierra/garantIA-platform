package es.uma.garantia.similares;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import es.uma.garantia.caso.EstadoCaso;

/** Búsqueda sin IA, cuando el servicio externo no está disponible (P11, actividad 5). */
class AlternativaSinIaTest {

	private static final List<CasoCandidato> CASOS = List.of(
			new CasoCandidato(1L, "Portátil que no enciende a los 8 meses", "Electrónica", EstadoCaso.ABIERTO,
					"Compré un portátil hace 8 meses y de repente no enciende."),
			new CasoCandidato(2L, "Lavadora con fuga de agua", "Electrodomésticos", EstadoCaso.RESUELTO,
					"La lavadora pierde agua en cada lavado."),
			new CasoCandidato(3L, "Cafetera que deja de calentar", "Electrodomésticos", EstadoCaso.ABIERTO,
					"La cafetera no calienta el agua."));

	@Test
	void eligeLosQueCompartenPalabras() {
		List<CasoCandidato> elegidos = AlternativaSinIa.elegir("Mi portátil no enciende desde ayer", null, CASOS);

		assertThat(elegidos).extracting(CasoCandidato::id).containsExactly(1L);
	}

	@Test
	void aIgualdadVaAntesElResuelto() {
		List<CasoCandidato> elegidos = AlternativaSinIa.elegir("Sale agua por debajo", null, CASOS);

		assertThat(elegidos).extracting(CasoCandidato::id).containsExactly(2L, 3L);
	}

	@Test
	void noTieneEnCuentaTildesNiMayusculas() {
		assertThat(AlternativaSinIa.palabras("PORTÁTIL Cafetera")).contains("portatil", "cafetera");
	}

	@Test
	void sinPalabrasEnComunNoDevuelveNada() {
		assertThat(AlternativaSinIa.elegir("La bicicleta tiene el cuadro oxidado", null, CASOS)).isEmpty();
	}
}
