import { describe, expect, it } from 'vitest'
import { rolDeSesion, vistaParaRol } from './roles'

describe('roles del panel', () => {
  it('identifica el rol de la sesión', () => {
    expect(rolDeSesion({ es_agronomo: true, es_administrador: false })).toBe('agronomo')
    expect(rolDeSesion({ es_agronomo: false, es_administrador: true })).toBe('administrador')
    expect(rolDeSesion({ es_agronomo: false, es_administrador: false })).toBeNull()
    expect(rolDeSesion(undefined)).toBeNull()
  })

  it('el agrónomo no abre las pantallas de administración', () => {
    expect(vistaParaRol('agronomo', 'usuarios')).toBe('resumen')
    expect(vistaParaRol('agronomo', 'administracion')).toBe('resumen')
    expect(vistaParaRol('agronomo', 'revisiones')).toBe('revisiones')
  })

  it('el administrador tiene su propio apartado', () => {
    expect(vistaParaRol('administrador', 'revisiones')).toBe('administracion')
    expect(vistaParaRol('administrador', 'resumen')).toBe('administracion')
    expect(vistaParaRol('administrador', 'usuarios')).toBe('usuarios')
    expect(vistaParaRol('administrador', 'administracion')).toBe('administracion')
  })

  it('cada función del administrador tiene su propio apartado', () => {
    expect(vistaParaRol('administrador', 'brotes')).toBe('brotes')
    expect(vistaParaRol('administrador', 'equipo')).toBe('equipo')
    expect(vistaParaRol('administrador', 'comunicados')).toBe('comunicados')
    expect(vistaParaRol('agronomo', 'brotes')).toBe('resumen')
  })
})
