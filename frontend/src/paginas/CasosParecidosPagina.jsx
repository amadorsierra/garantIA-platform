import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { obtenerCategorias } from '../api/casos'
import { buscarCasosSimilares } from '../api/similares'
import AvisoError from '../componentes/AvisoError'
import EtiquetaEstado from '../componentes/EtiquetaEstado'
import { LONGITUD_MAXIMA, validarDescripcion } from '../validacion/similares'

const MENSAJE_ERROR = 'No se ha podido hacer la búsqueda'

// P11 · Casos del foro parecidos al problema del usuario (HU-05/HU-18).
// El backend pide a la IA que elija los casos; si la IA no está disponible, busca por palabras.
export default function CasosParecidosPagina() {
  const [descripcion, setDescripcion] = useState('')
  const [categoria, setCategoria] = useState('')
  const [categorias, setCategorias] = useState([])
  const [errorCampo, setErrorCampo] = useState('')
  const [estado, setEstado] = useState('inicio')
  const [resultado, setResultado] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    obtenerCategorias()
      .then(setCategorias)
      .catch(() => setCategorias([]))
  }, [])

  async function buscar() {
    const errorValidacion = validarDescripcion(descripcion)
    setErrorCampo(errorValidacion)
    if (errorValidacion) {
      return
    }

    setEstado('buscando')
    setError('')
    try {
      setResultado(await buscarCasosSimilares(descripcion.trim(), categoria))
      setEstado('resultado')
    } catch (excepcion) {
      if (excepcion.errores && excepcion.errores.descripcion) {
        setErrorCampo(excepcion.errores.descripcion)
        setEstado('inicio')
      } else {
        setError(excepcion.estado === 403 ? excepcion.message : MENSAJE_ERROR)
        setEstado('error')
      }
    }
  }

  function enviar(evento) {
    evento.preventDefault()
    buscar()
  }

  return (
    <section className="tarjeta tarjeta-ancha">
      <h1>Buscar casos parecidos</h1>
      <p className="subtitulo">
        Cuéntanos tu problema y te enseñamos casos del foro de personas a las que les pasó algo parecido.
      </p>

      <form onSubmit={enviar} noValidate>
        <div className="campo">
          <label htmlFor="descripcion-problema">Describe tu problema</label>
          <textarea id="descripcion-problema" rows="6" value={descripcion}
            maxLength={LONGITUD_MAXIMA}
            aria-invalid={errorCampo ? 'true' : 'false'}
            aria-describedby={errorCampo ? 'descripcion-error' : 'descripcion-ayuda'}
            onChange={(evento) => setDescripcion(evento.target.value)} />
          {errorCampo ? (
            <p id="descripcion-error" className="campo-error">⚠ {errorCampo}</p>
          ) : (
            <p id="descripcion-ayuda" className="campo-ayuda">
              Qué producto es, qué le pasa y qué te ha dicho la tienda. No hace falta que pongas datos personales.
            </p>
          )}
        </div>

        <div className="campo">
          <label htmlFor="categoria-problema">Categoría (opcional)</label>
          <select id="categoria-problema" value={categoria} onChange={(evento) => setCategoria(evento.target.value)}>
            <option value="">Sin indicar</option>
            {categorias.map((nombre) => (
              <option key={nombre} value={nombre}>{nombre}</option>
            ))}
          </select>
        </div>

        <button type="submit" className="boton" disabled={estado === 'buscando'}>
          {estado === 'buscando' ? 'Buscando…' : 'Buscar casos parecidos'}
        </button>
      </form>

      {estado === 'error' && <AvisoError mensaje={error} onReintentar={buscar} />}

      {estado === 'resultado' && <Resultado resultado={resultado} />}
    </section>
  )
}

function Resultado({ resultado }) {
  const { casos, generadoConIa, datosOcultados, aviso } = resultado

  return (
    <div className="resultado-similares" aria-live="polite">
      {datosOcultados > 0 && (
        <p role="status" className="nota-similares">
          Hemos quitado {datosOcultados === 1 ? '1 dato personal' : datosOcultados + ' datos personales'} de tu
          texto antes de enviarlo al asistente.
        </p>
      )}

      {aviso && <p className="aviso-similares">{aviso}</p>}

      {generadoConIa && casos.length > 0 && (
        <p className="nota-similares">
          Sugerencias generadas por un asistente de IA: pueden no ser exactas. Abre cada caso para comprobar si
          de verdad se parece al tuyo.
        </p>
      )}

      {casos.length === 0 ? (
        <p className="sin-resultados">No hemos encontrado casos parecidos a tu problema.</p>
      ) : (
        <ol className="lista-casos" aria-label="Casos parecidos">
          {casos.map((caso) => (
            <li key={caso.id}>
              <Link to={'/casos/' + caso.id} className="tarjeta-caso">
                <span className="tarjeta-caso-cabecera">
                  <strong>{caso.titulo}</strong>
                  <EtiquetaEstado estado={caso.estado} />
                </span>
                <span className="tarjeta-caso-datos">{caso.categoria}</span>
                {caso.motivo && <span className="motivo-similar">{caso.motivo}</span>}
              </Link>
            </li>
          ))}
        </ol>
      )}
    </div>
  )
}
