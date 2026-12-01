import { describe, expect, it } from 'vitest'
import { construirRuta, parsearRuta } from './ruta'

describe('administración', () => {
  it('reconoce la sección de administración', () => {
    expect(parsearRuta('#/administracion')).toEqual({ vista: 'administracion', parcelaId: null })
  })

  it('construye su enlace', () => {
    expect(construirRuta('administracion')).toBe('#/administracion')
  })

  it('reconoce el enlace de cada función del administrador', () => {
    expect(parsearRuta('#/brotes')).toEqual({ vista: 'brotes', parcelaId: null })
    expect(parsearRuta('#/equipo')).toEqual({ vista: 'equipo', parcelaId: null })
    expect(parsearRuta('#/comunicados')).toEqual({ vista: 'comunicados', parcelaId: null })
    expect(construirRuta('brotes')).toBe('#/brotes')
    expect(construirRuta('equipo')).toBe('#/equipo')
    expect(construirRuta('comunicados')).toBe('#/comunicados')
  })
})
