package es.uma.garantia.privacidad;

import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Sustituye los datos personales de un texto por una marca con su tipo, por ejemplo
 * «Llamadme al 612 345 678» → «Llamadme al [TELEFONO]» (P11).
 *
 * Se usa antes de enviar un texto a un servicio externo de IA, como decidimos en la P9:
 * «todo texto pasa por el detector de HU-08 antes de salir hacia la IA».
 */
@Component
public class OcultadorDatosSensibles {

	private final DetectorDatosSensibles detector;

	public OcultadorDatosSensibles(DetectorDatosSensibles detector) {
		this.detector = detector;
	}

	public TextoOculto ocultar(String texto) {
		if (texto == null || texto.isEmpty()) {
			return new TextoOculto(texto, 0);
		}
		List<Deteccion> detecciones = detector.detectar(texto);
		StringBuilder resultado = new StringBuilder();
		int posicion = 0;
		for (Deteccion deteccion : detecciones) {
			resultado.append(texto, posicion, deteccion.inicio());
			resultado.append('[').append(deteccion.tipo().name()).append(']');
			posicion = deteccion.fin();
		}
		resultado.append(texto.substring(posicion));
		return new TextoOculto(resultado.toString(), detecciones.size());
	}

	/** Texto con los datos personales sustituidos y cuántos se han ocultado. */
	public record TextoOculto(String texto, int datosOcultados) {
	}
}
