package es.uma.garantia.privacidad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import es.uma.garantia.privacidad.OcultadorDatosSensibles.TextoOculto;

/** Ocultar datos personales antes de enviar un texto a la IA (P11). */
class OcultadorDatosSensiblesTest {

	private final OcultadorDatosSensibles ocultador = new OcultadorDatosSensibles(new DetectorPorReglas());

	@Test
	void sustituyeCadaDatoPorSuTipo() {
		TextoOculto resultado = ocultador.ocultar("Soy María García López, llamadme al 612 345 678 o escribid a maria@correo.es");

		assertThat(resultado.texto()).isEqualTo("Soy [NOMBRE_COMPLETO], llamadme al [TELEFONO] o escribid a [EMAIL]");
		assertThat(resultado.datosOcultados()).isEqualTo(3);
	}

	@Test
	void unTextoSinDatosQuedaIgual() {
		TextoOculto resultado = ocultador.ocultar("Mi portátil no enciende a los 8 meses");

		assertThat(resultado.texto()).isEqualTo("Mi portátil no enciende a los 8 meses");
		assertThat(resultado.datosOcultados()).isZero();
	}
}
