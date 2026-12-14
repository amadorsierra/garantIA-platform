import { peticion } from './cliente'

// P11 · POST /api/casos/similares
// La IA la llama el backend: la clave de DeepSeek nunca llega al navegador.
export function buscarCasosSimilares(descripcion, categoria) {
  const cuerpo = { descripcion }
  if (categoria) {
    cuerpo.categoria = categoria
  }
  return peticion('/casos/similares', { metodo: 'POST', cuerpo })
}
