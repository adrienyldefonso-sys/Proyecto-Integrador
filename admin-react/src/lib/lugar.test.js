import { describe, expect, it } from 'vitest'
import { nombreDeLugar } from './lugar'

describe('nombreDeLugar', () => {
  it('usa la localidad y la región', () => {
    expect(nombreDeLugar({ address: { municipality: 'Trujillo', county: 'Trujillo', state: 'La Libertad' } })).toBe(
      'Trujillo, La Libertad',
    )
  })

  it('no repite el mismo nombre dos veces', () => {
    expect(nombreDeLugar({ address: { town: 'Huanchaco', state: 'Huanchaco' } })).toBe('Huanchaco')
  })

  it('si no hay dirección, usa las dos primeras partes del texto completo', () => {
    expect(nombreDeLugar({ display_name: 'Calle Real, Distrito Y, Provincia Z, Perú' })).toBe(
      'Calle Real, Distrito Y',
    )
  })

  it('sin datos devuelve null', () => {
    expect(nombreDeLugar({})).toBeNull()
    expect(nombreDeLugar(null)).toBeNull()
  })
})
