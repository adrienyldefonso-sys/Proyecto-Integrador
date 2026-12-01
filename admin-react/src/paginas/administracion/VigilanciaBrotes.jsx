import { useMemo } from 'react'
import { formatearFecha } from '../../lib/formato'
import ErrorCarga from '../../componentes/comunes/ErrorCarga'
import EstadoVacio from '../../componentes/comunes/EstadoVacio'
import Esqueleto from '../../componentes/comunes/Esqueleto'
import Insignia from '../../componentes/comunes/Insignia'
import MapaLeaflet from '../../componentes/mapas/MapaLeaflet'

const OPCIONES_DIAS = [
  [7, '7 días'],
  [14, '14 días'],
  [30, '30 días'],
]
const OPCIONES_KM = [
  [0.5, '500 m'],
  [1, '1 km'],
  [2, '2 km'],
]
const CLASE_NIVEL = { ALTA: 'mapa-nivel-alta', MEDIA: 'mapa-nivel-media' }
const LEYENDA_NIVELES = [
  { color: 'var(--alta)', nombre: 'Nivel alto', detalle: 'Foco con muchas parcelas con tizón juntas' },
  { color: 'var(--media)', nombre: 'Nivel medio', detalle: 'Foco con pocas parcelas con tizón juntas' },
  { color: 'var(--neutro)', nombre: 'Sin foco', detalle: 'Parcela con tizón, sin otra parcela cerca' },
]

export default function VigilanciaBrotes({ brotes, filtros, onFiltros }) {
  const { datos, error, cargando, recargar } = brotes

  const marcadores = useMemo(() => {
    if (!datos) return []
    // El nivel de cada foco se busca por su número (id), que es el que trae cada parcela
    const nivelDeFoco = new Map(datos.focos.map((foco) => [foco.id, foco.nivel]))
    return datos.puntos.map((punto) => ({
      id: punto.id,
      latitud: punto.latitud,
      longitud: punto.longitud,
      clase: CLASE_NIVEL[nivelDeFoco.get(punto.foco)] ?? 'mapa-nivel-sin',
      titulo: `${punto.nombre} · ${formatearFecha(punto.fecha)}`,
    }))
  }, [datos])

  return (
    <section className="tarjeta-panel admin-bloque admin-bloque-ancho" aria-labelledby="titulo-brotes">
      <div className="admin-cabecera-bloque">
        <div>
          <h3 className="titulo-seccion" id="titulo-brotes">Vigilancia de brotes</h3>
          <p className="muted">Parcelas con tizón tardío cercanas entre sí, en el periodo elegido.</p>
        </div>
        <div className="admin-filtros">
          <div className="segmentos" role="group" aria-label="Periodo">
            {OPCIONES_DIAS.map(([valor, etiqueta]) => (
              <button
                key={valor}
                type="button"
                className={`segmento-btn${filtros.dias === valor ? ' activa' : ''}`}
                aria-pressed={filtros.dias === valor}
                onClick={() => onFiltros({ ...filtros, dias: valor })}
              >
                {etiqueta}
              </button>
            ))}
          </div>
          <div className="segmentos" role="group" aria-label="Distancia entre parcelas">
            {OPCIONES_KM.map(([valor, etiqueta]) => (
              <button
                key={valor}
                type="button"
                className={`segmento-btn${filtros.km === valor ? ' activa' : ''}`}
                aria-pressed={filtros.km === valor}
                onClick={() => onFiltros({ ...filtros, km: valor })}
              >
                {etiqueta}
              </button>
            ))}
          </div>
        </div>
      </div>

      {error ? (
        <ErrorCarga error={error} titulo="No se pudieron cargar los brotes" onReintentar={recargar} />
      ) : cargando || !datos ? (
        <Esqueleto alto="360px" radio="14px" />
      ) : (
        <>
          <section className="kpis" aria-label="Resumen de brotes">
            <article className={`kpi${datos.focos.length > 0 ? ' kpi-alta' : ''}`}>
              <div>
                <p className="kpi-etiqueta">Focos detectados</p>
                <p className="kpi-valor">{datos.focos.length}</p>
              </div>
            </article>
            <article className="kpi">
              <div>
                <p className="kpi-etiqueta">Parcelas afectadas</p>
                <p className="kpi-valor">{datos.parcelas_afectadas}</p>
              </div>
            </article>
            <article className="kpi">
              <div>
                <p className="kpi-etiqueta">Detecciones</p>
                <p className="kpi-valor">{datos.detecciones}</p>
              </div>
            </article>
          </section>

          <div className="admin-grid-dos">
            <figure className="mapa-brotes-caja">
              {marcadores.length === 0 ? (
                <EstadoVacio icono="parcela" titulo="Sin detecciones en este periodo">
                  Cuando los agricultores reporten tizón con ubicación, aparecerán aquí.
                </EstadoVacio>
              ) : (
                <>
                  <MapaLeaflet marcadores={marcadores} />
                  <div className="mapa-leyenda">
                    <p className="mapa-leyenda-titulo">Qué significa cada color</p>
                    <ul className="mapa-leyenda-lista">
                      {LEYENDA_NIVELES.map((item) => (
                        <li key={item.nombre}>
                          <span className="punto-color" style={{ background: item.color }} aria-hidden="true" />
                          <strong>{item.nombre}</strong>
                          <span className="muted"> · {item.detalle}</span>
                        </li>
                      ))}
                    </ul>
                    <p className="mapa-leyenda-nota">
                      Cada punto es una parcela con tizón. Pasa el cursor sobre un punto para ver su nombre y fecha.
                    </p>
                  </div>
                </>
              )}
            </figure>

            <div className="foco-lista">
              {datos.focos.length === 0 ? (
                datos.detecciones > 0 ? (
                  <EstadoVacio icono="alerta" titulo="Hay tizón, pero sin focos">
                    {`Hay ${datos.parcelas_afectadas} parcelas con tizón, pero ninguna está cerca de otra con esta distancia. Prueba 2 km o un periodo mayor.`}
                  </EstadoVacio>
                ) : (
                  <EstadoVacio icono="ok" titulo="Sin tizón en este periodo">
                    No hay detecciones de tizón. Cambia el periodo o la distancia para revisar otra vez.
                  </EstadoVacio>
                )
              ) : (
                datos.focos.map((foco) => (
                  <article key={foco.id} className="foco-tarjeta">
                    <div className="foco-cabecera">
                      <strong>Foco {foco.id} · {foco.parcelas} parcelas</strong>
                      <Insignia tono={foco.nivel === 'ALTA' ? 'alta' : 'media'} texto={foco.nivel === 'ALTA' ? 'Nivel alto' : 'Nivel medio'} />
                    </div>
                    <p className="foco-datos">
                      <span>{foco.detecciones} detecciones</span>
                      <span>{foco.confirmadas} confirmadas por agrónomo</span>
                      <span>Del {formatearFecha(foco.primera)} al {formatearFecha(foco.ultima)}</span>
                    </p>
                    <ul className="foco-parcelas">
                      {foco.lista.map((parcela) => (
                        <li key={parcela.id}>
                          {parcela.nombre} <span className="muted">· {parcela.agricultor}</span>
                        </li>
                      ))}
                    </ul>
                  </article>
                ))
              )}
            </div>
          </div>
        </>
      )}
    </section>
  )
}
