import { COLOR_MAPA, proyectar } from '../mapa'
import { formatearFecha } from '../formato'
import ErrorCarga from './ErrorCarga'
import EstadoVacio from './EstadoVacio'
import Esqueleto from './Esqueleto'
import Insignia from './Insignia'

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

export default function VigilanciaBrotes({ brotes, filtros, onFiltros }) {
  const { datos, error, cargando, recargar } = brotes
  const puntos = datos ? proyectar(datos.puntos) : []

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
        <Esqueleto alto="260px" radio="14px" />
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
              {puntos.length === 0 ? (
                <EstadoVacio icono="parcela" titulo="Sin detecciones en este periodo">
                  Cuando los agricultores reporten tizón con ubicación, aparecerán aquí.
                </EstadoVacio>
              ) : (
                <>
                  <svg viewBox="0 0 360 260" className="mapa-brotes" role="img" aria-label={`Mapa de ${puntos.length} parcelas con tizón`}>
                    {puntos.map((punto) => (
                      <circle
                        key={punto.id}
                        cx={punto.x}
                        cy={punto.y}
                        r="8"
                        style={{ fill: punto.foco ? COLOR_MAPA[datos.focos[punto.foco - 1].nivel] : COLOR_MAPA.SIN_FOCO }}
                        stroke="#ffffff"
                        strokeWidth="2"
                      >
                        <title>{`${punto.nombre} · ${formatearFecha(punto.fecha)}`}</title>
                      </circle>
                    ))}
                  </svg>
                  <figcaption className="muted">
                    Naranja: foco de nivel alto. Amarillo: nivel medio. Gris: parcela sin foco.
                  </figcaption>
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
                      <Insignia tono={foco.nivel === 'ALTA' ? 'alta' : 'media'}>
                        {foco.nivel === 'ALTA' ? 'Nivel alto' : 'Nivel medio'}
                      </Insignia>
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
