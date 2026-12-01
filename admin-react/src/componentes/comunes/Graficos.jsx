import { segmentosDona, totalFila } from '../../lib/graficos'
import EstadoVacio from './EstadoVacio'

const RADIO_DONA = 52
const CIRCUNFERENCIA = 2 * Math.PI * RADIO_DONA

// Barras horizontales apiladas. Cada fila tiene segmentos con nombre, valor y color.
export function GraficoBarras({ titulo, filas, leyenda = [], vacio = 'Sin datos todavía.' }) {
  if (filas.length === 0) {
    return <EstadoVacio icono="persona" titulo={vacio} />
  }
  const maximo = Math.max(1, ...filas.map(totalFila))

  return (
    <figure className="grafico-barras" aria-label={titulo}>
      {filas.map((fila) => {
        const total = totalFila(fila)
        return (
          <div key={fila.etiqueta} className="barra-fila">
            <span className="barra-etiqueta" title={fila.etiqueta}>{fila.etiqueta}</span>
            <div className="barra-pista" role="img" aria-label={`${fila.etiqueta}: ${total}`}>
              {fila.segmentos.map((segmento) =>
                segmento.valor > 0 ? (
                  <span
                    key={segmento.nombre}
                    className="barra-tramo"
                    style={{ width: `${(100 * segmento.valor) / maximo}%`, background: segmento.color }}
                    title={`${segmento.nombre}: ${segmento.valor}`}
                  />
                ) : null,
              )}
            </div>
            <span className="barra-valor">{total}</span>
          </div>
        )
      })}
      {leyenda.length > 0 && (
        <ul className="leyenda-grafico leyenda-fila">
          {leyenda.map((item) => (
            <li key={item.nombre}>
              <span className="punto-color" style={{ background: item.color }} aria-hidden="true" />
              {item.nombre}
            </li>
          ))}
        </ul>
      )}
    </figure>
  )
}

// Dona con el total en el centro y la leyenda con cantidades y porcentajes.
export function GraficoDona({ titulo, datos, etiquetaCentro }) {
  const segmentos = segmentosDona(datos, CIRCUNFERENCIA)
  const total = datos.reduce((suma, dato) => suma + dato.valor, 0)

  return (
    <figure className="grafico-dona">
      <svg viewBox="0 0 140 140" width="160" height="160" role="img" aria-label={`${titulo}: ${total} en total`}>
        <circle cx="70" cy="70" r={RADIO_DONA} fill="none" style={{ stroke: 'var(--neutro-fondo)' }} strokeWidth="18" />
        {segmentos
          .filter((segmento) => segmento.longitud > 0)
          .map((segmento) => (
            <circle
              key={segmento.nombre}
              cx="70"
              cy="70"
              r={RADIO_DONA}
              fill="none"
              style={{ stroke: segmento.color }}
              strokeWidth="18"
              strokeDasharray={`${segmento.longitud} ${CIRCUNFERENCIA - segmento.longitud}`}
              strokeDashoffset={-segmento.desplazamiento}
              transform="rotate(-90 70 70)"
            >
              <title>{`${segmento.nombre}: ${segmento.valor}`}</title>
            </circle>
          ))}
        <text x="70" y="68" textAnchor="middle" className="dona-total">{total}</text>
        <text x="70" y="86" textAnchor="middle" className="dona-etiqueta">{etiquetaCentro}</text>
      </svg>
      <ul className="leyenda-grafico">
        {segmentos.map((segmento) => (
          <li key={segmento.nombre}>
            <span className="punto-color" style={{ background: segmento.color }} aria-hidden="true" />
            {segmento.nombre}
            <strong>{segmento.valor}</strong>
            <span className="muted">({segmento.porcentaje}%)</span>
          </li>
        ))}
      </ul>
    </figure>
  )
}
