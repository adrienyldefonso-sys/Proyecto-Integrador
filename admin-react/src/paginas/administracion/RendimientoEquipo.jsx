import { useState } from 'react'
import { obtenerRendimiento } from '../../lib/api'
import { useCarga } from '../../hooks/useCarga'
import EstadoVacio from '../../componentes/comunes/EstadoVacio'
import ErrorCarga from '../../componentes/comunes/ErrorCarga'
import Esqueleto from '../../componentes/comunes/Esqueleto'
import { GraficoBarras, GraficoDona } from '../../componentes/comunes/Graficos'

const OPCIONES_DIAS = [
  [7, '7 días'],
  [30, '30 días'],
  [90, '90 días'],
]
const COLOR_CONFIRMADAS = 'var(--ok)'
const COLOR_CORREGIDAS = 'var(--terracota)'
const COLOR_PENDIENTES = 'var(--alta)'

// Convierte horas a un texto corto: "35 min", "4.5 h" o "Sin datos".
function textoHoras(horas) {
  if (horas === null || horas === undefined) return 'Sin datos'
  if (horas < 1) return `${Math.round(horas * 60)} min`
  return `${horas.toFixed(1)} h`
}

export default function RendimientoEquipo() {
  const [dias, setDias] = useState(30)
  const rendimiento = useCarga(() => obtenerRendimiento(dias), [dias], { refrescoMs: 60000 })
  const datos = rendimiento.datos

  const leyenda = [
    { nombre: 'Confirmadas', color: COLOR_CONFIRMADAS },
    { nombre: 'Corregidas', color: COLOR_CORREGIDAS },
  ]

  return (
    <section className="tarjeta-panel admin-bloque admin-bloque-ancho" aria-labelledby="titulo-rendimiento">
      <div className="admin-cabecera-bloque">
        <div>
          <h3 className="titulo-seccion" id="titulo-rendimiento">Rendimiento del equipo</h3>
          <p className="muted">Revisiones que hizo cada agrónomo y cuánto tardó en responder.</p>
        </div>
        <div className="segmentos" role="group" aria-label="Periodo">
          {OPCIONES_DIAS.map(([valor, etiqueta]) => (
            <button
              key={valor}
              type="button"
              className={`segmento-btn${dias === valor ? ' activa' : ''}`}
              aria-pressed={dias === valor}
              onClick={() => setDias(valor)}
            >
              {etiqueta}
            </button>
          ))}
        </div>
      </div>

      {rendimiento.error ? (
        <ErrorCarga
          error={rendimiento.error}
          titulo="No se pudo cargar el rendimiento"
          onReintentar={rendimiento.recargar}
        />
      ) : !datos ? (
        <Esqueleto alto="260px" radio="14px" />
      ) : (
        <>
          <section className="kpis" aria-label="Estado de las revisiones">
            <article className={`kpi${datos.pendientes > 0 ? ' kpi-media' : ''}`}>
              <div>
                <p className="kpi-etiqueta">Pendientes ahora</p>
                <p className="kpi-valor">{datos.pendientes}</p>
              </div>
            </article>
            <article className={`kpi${datos.vencidas > 0 ? ' kpi-alta' : ''}`}>
              <div>
                <p className="kpi-etiqueta">Vencidas (más de 48 h)</p>
                <p className="kpi-valor">{datos.vencidas}</p>
              </div>
            </article>
            <article className="kpi">
              <div>
                <p className="kpi-etiqueta">Tiempo medio de respuesta</p>
                <p className="kpi-valor">{textoHoras(datos.tiempo_medio_horas)}</p>
              </div>
            </article>
          </section>

          <div className="admin-grid-dos">
            <div>
              <h4 className="titulo-seccion">Revisiones por agrónomo</h4>
              <GraficoBarras
                titulo="Revisiones por agrónomo"
                vacio="No hay agrónomos registrados."
                leyenda={leyenda}
                filas={datos.agronomos.map((agronomo) => ({
                  etiqueta: agronomo.activo ? agronomo.usuario : `${agronomo.usuario} (inactivo)`,
                  segmentos: [
                    { nombre: 'Confirmadas', valor: agronomo.confirmadas, color: COLOR_CONFIRMADAS },
                    { nombre: 'Corregidas', valor: agronomo.corregidas, color: COLOR_CORREGIDAS },
                  ],
                }))}
              />
              <ul className="tiempos-agronomos">
                {datos.agronomos.map((agronomo) => (
                  <li key={agronomo.usuario}>
                    <span>{agronomo.usuario}</span>
                    <span className="muted">
                      {agronomo.revisadas} revisiones · responde en {textoHoras(agronomo.tiempo_medio_horas)}
                    </span>
                  </li>
                ))}
              </ul>
            </div>

            <div>
              <h4 className="titulo-seccion">Estado de las revisiones</h4>
              {datos.estados.confirmadas + datos.estados.corregidas + datos.estados.pendientes === 0 ? (
                <EstadoVacio icono="revisar" titulo="Sin revisiones todavía" />
              ) : (
                <GraficoDona
                  titulo="Estado de las revisiones"
                  etiquetaCentro="revisiones"
                  datos={[
                    { nombre: 'Confirmadas', valor: datos.estados.confirmadas, color: COLOR_CONFIRMADAS },
                    { nombre: 'Corregidas', valor: datos.estados.corregidas, color: COLOR_CORREGIDAS },
                    { nombre: 'Pendientes', valor: datos.estados.pendientes, color: COLOR_PENDIENTES },
                  ]}
                />
              )}
            </div>
          </div>
        </>
      )}
    </section>
  )
}
