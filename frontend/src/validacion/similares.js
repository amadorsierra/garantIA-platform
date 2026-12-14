// P11 · Misma regla que el backend (BusquedaSimilaresRequest): se avisa antes de enviar nada
export const LONGITUD_MINIMA = 20
export const LONGITUD_MAXIMA = 2000

export function validarDescripcion(texto) {
  const limpio = texto.trim()
  if (limpio === '') {
    return 'Describe tu problema'
  }
  if (limpio.length < LONGITUD_MINIMA || limpio.length > LONGITUD_MAXIMA) {
    return 'La descripción debe tener entre ' + LONGITUD_MINIMA + ' y ' + LONGITUD_MAXIMA + ' caracteres'
  }
  return ''
}
