import { describe, expect, it } from 'vitest'
import { zonaMasDensa } from './vista'

describe('zonaMasDensa', () => {
  it('elige el punto del grupo más grande, no el más aislado', () => {
    const puntos = [
      { id: 'lejano', latitud: -12.0, longitud: -77.0 },
      { id: 'a', latitud: -8.11, longitud: -79.02 },
      { id: 'b', latitud: -8.12, longitud: -79.03 },
      { id: 'c', latitud: -8.13, longitud: -79.01 },
    ]
    expect(zonaMasDensa(puntos).id).toBe('a')
  })

  it('sin puntos devuelve null', () => {
    expect(zonaMasDensa([])).toBeNull()
  })
})
