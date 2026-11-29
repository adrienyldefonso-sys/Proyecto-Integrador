import { describe, expect, it } from 'vitest'
import { proyectar } from './mapa'

describe('proyectar', () => {
  it('mantiene dentro del lienzo a todas las parcelas', () => {
    const puntos = [
      { id: 'a', latitud: -12.0, longitud: -77.0 },
      { id: 'b', latitud: -12.01, longitud: -76.99 },
      { id: 'c', latitud: -12.02, longitud: -77.01 },
    ]
    proyectar(puntos, 360, 260, 26).forEach((punto) => {
      expect(punto.x).toBeGreaterThanOrEqual(0)
      expect(punto.x).toBeLessThanOrEqual(360)
      expect(punto.y).toBeGreaterThanOrEqual(0)
      expect(punto.y).toBeLessThanOrEqual(260)
    })
  })

  it('pone el norte arriba y el este a la derecha', () => {
    const [norte, sur] = proyectar([
      { id: 'norte', latitud: -12.0, longitud: -77.0 },
      { id: 'sur', latitud: -12.1, longitud: -77.0 },
    ])
    expect(norte.y).toBeLessThan(sur.y)
    const [oeste, este] = proyectar([
      { id: 'oeste', latitud: -12.0, longitud: -77.0 },
      { id: 'este', latitud: -12.0, longitud: -76.9 },
    ])
    expect(oeste.x).toBeLessThan(este.x)
  })

  it('un solo punto queda centrado y sin dividir por cero', () => {
    const [punto] = proyectar([{ id: 'unico', latitud: -12.0, longitud: -77.0 }], 360, 260, 26)
    expect(Number.isFinite(punto.x)).toBe(true)
    expect(Number.isFinite(punto.y)).toBe(true)
    expect(punto.x).toBeCloseTo(180, 0)
  })

  it('sin puntos devuelve una lista vacía', () => {
    expect(proyectar([])).toEqual([])
  })
})
