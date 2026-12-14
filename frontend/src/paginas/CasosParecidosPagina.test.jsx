import { fireEvent, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { renderizar, simularApi } from '../pruebas/utilidades'
import CasosParecidosPagina from './CasosParecidosPagina'

const PROBLEMA = 'Mi portátil no enciende a los 10 meses de comprarlo'

const CON_IA = {
  casos: [
    { id: 1, titulo: 'Portátil que no enciende a los 8 meses', categoria: 'Electrónica', estado: 'ABIERTO',
      motivo: 'Mismo producto y la tienda alega un golpe.' },
    { id: 2, titulo: 'Lavadora con fuga de agua', categoria: 'Electrodomésticos', estado: 'RESUELTO',
      motivo: 'El servicio técnico no lo arregla.' }
  ],
  generadoConIa: true,
  datosOcultados: 0,
  aviso: null
}

// Responde a las categorías y a la búsqueda; "busqueda" decide la respuesta de esta última
function api(busqueda) {
  return simularApi((url) => {
    if (url === '/api/casos/categorias') {
      return { estado: 200, cuerpo: ['Electrodomésticos', 'Electrónica'] }
    }
    return busqueda()
  })
}

function escribirYBuscar(texto) {
  fireEvent.change(screen.getByLabelText('Describe tu problema'), { target: { value: texto } })
  fireEvent.click(screen.getByRole('button', { name: 'Buscar casos parecidos' }))
}

function llamadasABusqueda(fetch) {
  return fetch.mock.calls.filter(([url]) => url === '/api/casos/similares')
}

describe('CasosParecidosPagina', () => {
  it('envía la descripción y la categoría elegida', async () => {
    const fetch = api(() => ({ estado: 200, cuerpo: CON_IA }))
    renderizar(<CasosParecidosPagina />)
    fireEvent.change(await screen.findByLabelText('Categoría (opcional)'), { target: { value: 'Electrónica' } })
    escribirYBuscar(PROBLEMA)

    await screen.findByRole('list', { name: 'Casos parecidos' })
    const [, opciones] = llamadasABusqueda(fetch)[0]
    expect(opciones.method).toBe('POST')
    expect(JSON.parse(opciones.body)).toEqual({ descripcion: PROBLEMA, categoria: 'Electrónica' })
  })

  it('muestra los casos con su motivo, su enlace y el aviso de que los sugiere la IA', async () => {
    api(() => ({ estado: 200, cuerpo: CON_IA }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar(PROBLEMA)

    const lista = await screen.findByRole('list', { name: 'Casos parecidos' })
    const enlaces = within(lista).getAllByRole('link')
    expect(enlaces).toHaveLength(2)
    expect(enlaces[0]).toHaveAttribute('href', '/casos/1')
    expect(enlaces[0]).toHaveTextContent('Portátil que no enciende a los 8 meses')
    expect(enlaces[0]).toHaveTextContent('Mismo producto y la tienda alega un golpe.')
    expect(screen.getByText(/asistente de IA: pueden no ser exactas/)).toBeInTheDocument()
  })

  it('avisa de los datos personales que se han quitado antes de enviar el texto', async () => {
    api(() => ({ estado: 200, cuerpo: { ...CON_IA, datosOcultados: 2 } }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar(PROBLEMA + '. Mi teléfono es 612 345 678')

    expect(await screen.findByRole('status')).toHaveTextContent('Hemos quitado 2 datos personales')
  })

  it('si la IA no está disponible muestra el aviso y los casos sin motivo', async () => {
    api(() => ({
      estado: 200,
      cuerpo: {
        casos: [{ id: 1, titulo: 'Portátil que no enciende a los 8 meses', categoria: 'Electrónica', estado: 'ABIERTO', motivo: null }],
        generadoConIa: false,
        datosOcultados: 0,
        aviso: 'El asistente de IA no está disponible ahora mismo.'
      }
    }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar(PROBLEMA)

    expect(await screen.findByText('El asistente de IA no está disponible ahora mismo.')).toBeInTheDocument()
    expect(screen.getAllByRole('link', { name: /Portátil/ })).toHaveLength(1)
    expect(screen.queryByText(/pueden no ser exactas/)).not.toBeInTheDocument()
  })

  it('indica cuando no hay casos parecidos', async () => {
    api(() => ({ estado: 200, cuerpo: { casos: [], generadoConIa: true, datosOcultados: 0, aviso: null } }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar('Mi bicicleta tiene el cuadro oxidado a los 6 meses')

    expect(await screen.findByText('No hemos encontrado casos parecidos a tu problema.')).toBeInTheDocument()
  })

  it('no envía una descripción demasiado corta (entrada no válida)', async () => {
    const fetch = api(() => ({ estado: 200, cuerpo: CON_IA }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar('No va')

    expect(await screen.findByText(/entre 20 y 2000 caracteres/)).toBeInTheDocument()
    expect(screen.getByLabelText('Describe tu problema')).toHaveAttribute('aria-invalid', 'true')
    expect(llamadasABusqueda(fetch)).toHaveLength(0)
  })

  it('no envía una descripción vacía', async () => {
    const fetch = api(() => ({ estado: 200, cuerpo: CON_IA }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar('   ')

    expect(await screen.findByText(/Describe tu problema$/, { selector: 'p' })).toBeInTheDocument()
    expect(llamadasABusqueda(fetch)).toHaveLength(0)
  })

  it('muestra en el campo el error de validación del servidor', async () => {
    api(() => ({ estado: 400, cuerpo: { mensaje: 'Hay datos que corregir', errores: { descripcion: 'La descripción no es válida' } } }))
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar(PROBLEMA)

    expect(await screen.findByText(/La descripción no es válida/)).toBeInTheDocument()
  })

  it('si falla la petición permite reintentar', async () => {
    let llamadas = 0
    api(() => {
      llamadas++
      return llamadas === 1 ? { estado: 500, cuerpo: {} } : { estado: 200, cuerpo: CON_IA }
    })
    renderizar(<CasosParecidosPagina />)
    escribirYBuscar(PROBLEMA)

    expect(await screen.findByRole('alert')).toHaveTextContent('No se ha podido hacer la búsqueda')
    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }))
    expect(await screen.findByRole('list', { name: 'Casos parecidos' })).toBeInTheDocument()
  })
})
