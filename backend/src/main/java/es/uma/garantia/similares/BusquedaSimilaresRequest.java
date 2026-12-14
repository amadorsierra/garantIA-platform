package es.uma.garantia.similares;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Petición de POST /api/casos/similares.
 *
 * @param descripcion el problema contado por el usuario, con sus palabras
 * @param categoria   opcional: la categoría del producto, si el usuario la ha elegido
 */
public record BusquedaSimilaresRequest(
		@NotBlank(message = "Describe tu problema")
		@Size(min = 20, max = 2000, message = "La descripción debe tener entre 20 y 2000 caracteres")
		String descripcion,

		@Size(max = 50, message = "La categoría no puede tener más de 50 caracteres")
		String categoria) {

	/** La descripción puede llevar datos personales: no se muestra en los logs. */
	@Override
	public String toString() {
		return "BusquedaSimilaresRequest[descripcion=" + (descripcion == null ? 0 : descripcion.length())
				+ " caracteres, categoria=" + categoria + "]";
	}
}
