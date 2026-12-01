import { describe, expect, it } from 'vitest'
import { COLOR_OTROS, PALETA_AGRICULTORES, colorDeAgricultores, distanciaKm, resumenZona } from './zona'

describe('distanciaKm', () => {
  it('mide un grado de longitud sobre el ecuador', () => {
    expect(distanciaKm(0, 0, 0, 1)).toBeCloseTo(111.19, 1)
  })

  it('la distancia a uno mismo es cero', () => {
    expect(distanciaKm(-12, -77, -12, -77)).toBe(0)
  })
})

describe('resumenZona', () => {
  const parcelas = [
    { id: 'a', latitud: -12.0, longitud: -77.0, usuario_id: 'u1' },
    { id: 'b', latitud: -12.001, longitud: -77.001, usuario_id: 'u1' },
    { id: 'c', latitud: -12.0, longitud: -77.01, usuario_id: 'u2' },
    { id: 'd', latitud: -13.0, longitud: -77.0, usuario_id: 'u3' },
  ]

  it('cuenta las parcelas dentro del radio y los agricultores distintos', () => {
    const resumen = resumenZona(parcelas, { latitud: -12.0, longitud: -77.0 }, 2)
    expect(resumen).toEqual({ parcelas: 3, agricultores: 2 })
  })

  it('sin centro o sin radio válido no llega nadie', () => {
    expect(resumenZona(parcelas, null, 2)).toEqual({ parcelas: 0, agricultores: 0 })
    expect(resumenZona(parcelas, { latitud: -12.0, longitud: -77.0 }, 0)).toEqual({ parcelas: 0, agricultores: 0 })
  })
})

describe('colorDeAgricultores', () => {
  it('asigna colores de la paleta en orden de aparición', () => {
    const colores = colorDeAgricultores([
      { usuario_id: 'u1' },
      { usuario_id: 'u2' },
      { usuario_id: 'u1' },
    ])
    expect(colores.get('u1')).toBe(PALETA_AGRICULTORES[0])
    expect(colores.get('u2')).toBe(PALETA_AGRICULTORES[1])
  })

  it('los agricultores que sobran usan el color de Otros', () => {
    const parcelas = PALETA_AGRICULTORES.map((_, i) => ({ usuario_id: `u${i}` }))
    parcelas.push({ usuario_id: 'extra' })
    expect(colorDeAgricultores(parcelas).get('extra')).toBe(COLOR_OTROS)
  })
})
