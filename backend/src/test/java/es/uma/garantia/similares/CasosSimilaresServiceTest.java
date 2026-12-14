package es.uma.garantia.similares;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import es.uma.garantia.caso.Caso;
import es.uma.garantia.caso.CasoRepository;
import es.uma.garantia.caso.EstadoCaso;
import es.uma.garantia.ia.ErrorServicioIa;
import es.uma.garantia.ia.ErrorServicioIa.Motivo;
import es.uma.garantia.ia.PeticionIa;
import es.uma.garantia.ia.PropiedadesIa;
import es.uma.garantia.ia.ProveedorIa;
import es.uma.garantia.privacidad.DetectorPorReglas;
import es.uma.garantia.privacidad.OcultadorDatosSensibles;
import es.uma.garantia.similares.ResultadoSimilares.CasoSimilar;
import es.uma.garantia.usuario.Usuario;
import tools.jackson.databind.json.JsonMapper;

/** Flujo completo de la búsqueda de casos similares, con la IA simulada (P11). */
class CasosSimilaresServiceTest {

	private static final String PROBLEMA = "Mi portátil no enciende a los 10 meses. Llamadme al 612 345 678.";

	private final CasoRepository casos = mock(CasoRepository.class);
	private final ProveedorIa proveedor = mock(ProveedorIa.class);
	private final CasosSimilaresService servicio = new CasosSimilaresService(casos, proveedor,
			new OcultadorDatosSensibles(new DetectorPorReglas()),
			new PropiedadesIa("url", "deepseek-flash", "sk-prueba", 20, 600, "v2"), JsonMapper.builder().build());

	private static Caso caso(long id, String titulo, String descripcion, String categoria, EstadoCaso estado) {
		Usuario autor = new Usuario("marta", "marta@garantia.local", "hash");
		Caso caso = new Caso(titulo, descripcion, autor, categoria, estado, LocalDateTime.now());
		ReflectionTestUtils.setField(caso, "id", id);
		return caso;
	}

	private void hayCasos(Caso... lista) {
		Page<Caso> pagina = new PageImpl<>(List.of(lista));
		when(casos.findAll(any(Pageable.class))).thenReturn(pagina);
	}

	private void hayCasosDeDemostracion() {
		hayCasos(
				caso(1, "Portátil que no enciende a los 8 meses",
						"Compré un portátil hace 8 meses y no enciende. Me atendió Álvaro Torres.", "Electrónica", EstadoCaso.ABIERTO),
				caso(2, "Lavadora con fuga de agua", "La lavadora pierde agua.", "Electrodomésticos", EstadoCaso.RESUELTO));
	}

	private PeticionIa peticionEnviada() {
		ArgumentCaptor<PeticionIa> captor = ArgumentCaptor.forClass(PeticionIa.class);
		verify(proveedor).completar(captor.capture());
		return captor.getValue();
	}

	@Test
	void devuelveLosCasosElegidosPorLaIaConSuMotivo() {
		hayCasosDeDemostracion();
		when(proveedor.completar(any())).thenReturn("{\"similares\": [{\"id\": 1, \"motivo\": \"Mismo portátil que no enciende\"}]}");

		ResultadoSimilares resultado = servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, null));

		assertThat(resultado.generadoConIa()).isTrue();
		assertThat(resultado.aviso()).isNull();
		assertThat(resultado.casos()).containsExactly(new CasoSimilar(1L, "Portátil que no enciende a los 8 meses",
				"Electrónica", EstadoCaso.ABIERTO, "Mismo portátil que no enciende"));
	}

	@Test
	void noEnviaALaIaLosDatosPersonalesDelUsuarioNiDeLosCasos() {
		hayCasosDeDemostracion();
		when(proveedor.completar(any())).thenReturn("{\"similares\": []}");

		ResultadoSimilares resultado = servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, null));

		PeticionIa enviada = peticionEnviada();
		assertThat(enviada.contenido())
				.doesNotContain("612 345 678", "Álvaro Torres", "marta", "marta@garantia.local")
				.contains("[TELEFONO]", "[NOMBRE_COMPLETO]");
		assertThat(resultado.datosOcultados()).isEqualTo(1);
	}

	@Test
	void separaLasInstruccionesEstablesDelContextoDeLaPeticion() {
		hayCasosDeDemostracion();
		when(proveedor.completar(any())).thenReturn("{\"similares\": []}");

		servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, "Electrónica"));

		PeticionIa enviada = peticionEnviada();
		assertThat(enviada.instrucciones()).isEqualTo(PromptsCasosSimilares.INSTRUCCIONES_V2).doesNotContain("portátil");
		assertThat(enviada.contenido()).contains("categoría: Electrónica", "Lavadora con fuga de agua", "\"id\":1");
		assertThat(enviada.salidaJson()).isTrue();
	}

	@Test
	void descartaLosCasosQueLaIaSeInventa() {
		hayCasosDeDemostracion();
		when(proveedor.completar(any())).thenReturn("{\"similares\": [{\"id\": 42, \"motivo\": \"Inventado\"}]}");

		ResultadoSimilares resultado = servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, null));

		assertThat(resultado.generadoConIa()).isTrue();
		assertThat(resultado.casos()).isEmpty();
	}

	@Test
	void siLaIaNoEstaDisponibleUsaLaAlternativaSinIa() {
		hayCasosDeDemostracion();
		when(proveedor.completar(any())).thenThrow(new ErrorServicioIa(Motivo.TIEMPO_AGOTADO, "Sin respuesta"));

		ResultadoSimilares resultado = servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, null));

		assertThat(resultado.generadoConIa()).isFalse();
		assertThat(resultado.aviso()).isEqualTo(CasosSimilaresService.AVISO_SIN_IA);
		assertThat(resultado.casos()).extracting(CasoSimilar::id).containsExactly(1L);
		assertThat(resultado.casos().get(0).motivo()).isNull();
	}

	@Test
	void siLaRespuestaNoTieneElFormatoPedidoUsaLaAlternativaSinIa() {
		hayCasosDeDemostracion();
		when(proveedor.completar(any())).thenReturn("El caso más parecido es el del portátil.");

		ResultadoSimilares resultado = servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, null));

		assertThat(resultado.generadoConIa()).isFalse();
		assertThat(resultado.casos()).extracting(CasoSimilar::id).containsExactly(1L);
	}

	@Test
	void sinCasosPublicadosNoLlamaALaIa() {
		hayCasos();

		ResultadoSimilares resultado = servicio.buscar(new BusquedaSimilaresRequest(PROBLEMA, null));

		verify(proveedor, never()).completar(any());
		assertThat(resultado.casos()).isEmpty();
		assertThat(resultado.aviso()).isEqualTo(CasosSimilaresService.AVISO_SIN_CASOS);
	}
}
