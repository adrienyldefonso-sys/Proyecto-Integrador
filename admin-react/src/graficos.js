// Cálculos de los gráficos. Son funciones puras, para poder probarlas sin el navegador.

// Reparte la circunferencia de una dona entre los valores, en el orden recibido.
export function segmentosDona(datos, circunferencia) {
  const total = datos.reduce((suma, dato) => suma + dato.valor, 0)
  let desplazamiento = 0
  return datos.map((dato) => {
    const longitud = total > 0 ? (dato.valor / total) * circunferencia : 0
    const segmento = {
      ...dato,
      longitud,
      desplazamiento,
      porcentaje: total > 0 ? Math.round((100 * dato.valor) / total) : 0,
    }
    desplazamiento += longitud
    return segmento
  })
}

// Total de una fila de barras apiladas.
export const totalFila = (fila) => fila.segmentos.reduce((suma, segmento) => suma + segmento.valor, 0)
