import { describe, expect, it } from 'vitest'
import { segmentosDona, totalFila } from './graficos'

describe('segmentosDona', () => {
  it('reparte la circunferencia según los valores', () => {
    const [primero, segundo] = segmentosDona(
      [
        { nombre: 'A', valor: 3 },
        { nombre: 'B', valor: 1 },
      ],
      100,
    )
    expect(primero.longitud).toBe(75)
    expect(primero.desplazamiento).toBe(0)
    expect(primero.porcentaje).toBe(75)
    expect(segundo.longitud).toBe(25)
    expect(segundo.desplazamiento).toBe(75)
    expect(segundo.porcentaje).toBe(25)
  })

  it('sin datos no dibuja arcos', () => {
    const segmentos = segmentosDona([{ nombre: 'A', valor: 0 }], 100)
    expect(segmentos[0].longitud).toBe(0)
    expect(segmentos[0].porcentaje).toBe(0)
  })
})

describe('totalFila', () => {
  it('suma los segmentos de una barra', () => {
    expect(
      totalFila({
        etiqueta: 'agronomo1',
        segmentos: [
          { nombre: 'Confirmadas', valor: 2 },
          { nombre: 'Corregidas', valor: 5 },
        ],
      }),
    ).toBe(7)
  })
})
