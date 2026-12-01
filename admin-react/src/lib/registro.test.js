import { describe, expect, it } from 'vitest'
import { errorDeRegistro } from './registro'

const constancia = (nombre = 'constancia.pdf', size = 1000) => ({ name: nombre, size })

const datosValidos = () => ({
  usuario: 'agro.perez',
  nombres: 'Lucía',
  apellidos: 'Pérez Quispe',
  correo: 'lucia.perez@example.com',
  cip: '123456',
  clave: 'Cosecha-2026!',
  confirmarClave: 'Cosecha-2026!',
  constancia: constancia(),
  declaracion: true,
})

describe('errorDeRegistro', () => {
  it('acepta una solicitud completa', () => {
    expect(errorDeRegistro(datosValidos())).toBe('')
  })

  it('pide un CIP de 5 a 8 números', () => {
    expect(errorDeRegistro({ ...datosValidos(), cip: '12A45' })).toMatch(/CIP/)
    expect(errorDeRegistro({ ...datosValidos(), cip: '123' })).toMatch(/CIP/)
  })

  it('exige una contraseña de al menos 8 caracteres y que coincida', () => {
    expect(errorDeRegistro({ ...datosValidos(), clave: 'corta', confirmarClave: 'corta' })).toMatch(/8 caracteres/)
    expect(errorDeRegistro({ ...datosValidos(), confirmarClave: 'Otra-Clave-2026' })).toMatch(/no coinciden/)
  })

  it('solo acepta constancias PDF, JPG o PNG de hasta 5 MB', () => {
    expect(errorDeRegistro({ ...datosValidos(), constancia: constancia('constancia.docx') })).toMatch(/PDF, JPG o PNG/)
    expect(errorDeRegistro({ ...datosValidos(), constancia: constancia('foto.JPG') })).toBe('')
    expect(errorDeRegistro({ ...datosValidos(), constancia: constancia('gigante.pdf', 6 * 1024 * 1024) })).toMatch(/5 MB/)
    expect(errorDeRegistro({ ...datosValidos(), constancia: null })).toMatch(/Adjunta/)
  })

  it('pide la declaración de que la información es veraz', () => {
    expect(errorDeRegistro({ ...datosValidos(), declaracion: false })).toMatch(/veraz/)
  })
})
