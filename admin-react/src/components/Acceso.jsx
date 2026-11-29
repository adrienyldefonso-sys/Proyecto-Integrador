import { useState } from 'react'
import { iniciarSesion } from '../api'
import Paisaje from './Paisaje'

const OPCIONES = [
  ['agronomo', 'Agrónomo', 'Revisiones, parcelas y alertas.'],
  ['administrador', 'Administrador', 'Administración del sistema y usuarios.'],
]

export default function Acceso({ onIngreso }) {
  const [usuario, setUsuario] = useState('')
  const [clave, setClave] = useState('')
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [verClave, setVerClave] = useState(false)
  const [como, setComo] = useState('agronomo')

  const entrar = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setError('')
    try {
      await iniciarSesion(usuario.trim(), clave, como)
      onIngreso()
    } catch (fallo) {
      setError(fallo.message)
      setClave('')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="acceso">
      <section className="acceso-tarjeta" aria-labelledby="titulo-acceso">
        <div className="resumen-hero acceso-hero">
          <Paisaje />
          <div className="resumen-hero-texto">
            <p className="resumen-kicker">OjoDChakra</p>
            <h1 className="resumen-titulo" id="titulo-acceso">Acceso al panel</h1>
            <p className="resumen-sub">Elige cómo entras y escribe tus datos.</p>
          </div>
        </div>

        <form className="acceso-form" onSubmit={entrar}>
          <div className="campo">
            <span id="etiqueta-como">Inicia como</span>
            <div className="segmentos acceso-como" role="group" aria-labelledby="etiqueta-como">
              {OPCIONES.map(([clave, etiqueta]) => (
                <button
                  key={clave}
                  type="button"
                  className={`segmento-btn${como === clave ? ' activa' : ''}`}
                  aria-pressed={como === clave}
                  onClick={() => {
                    setComo(clave)
                    setError('')
                  }}
                >
                  {etiqueta}
                </button>
              ))}
            </div>
            <p className="acceso-ayuda">{OPCIONES.find(([clave]) => clave === como)?.[2]}</p>
          </div>

          <label className="campo">
            <span>Usuario</span>
            <input
              value={usuario}
              onChange={(e) => setUsuario(e.target.value)}
              autoComplete="username"
              autoFocus
              required
            />
          </label>
          <label className="campo">
            <span>Contraseña</span>
            <div className="clave-caja">
              <input
                type={verClave ? 'text' : 'password'}
                value={clave}
                onChange={(e) => setClave(e.target.value)}
                autoComplete="current-password"
                required
              />
              <button
                type="button"
                className="ver-clave"
                onClick={() => setVerClave((v) => !v)}
                aria-label={verClave ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                aria-pressed={verClave}
                title={verClave ? 'Ocultar contraseña' : 'Mostrar contraseña'}
              >
                {verClave ? (
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                    <path d="M17.94 17.94A10.07 10.07 0 0 1 12 19c-7 0-11-7-11-7a18.5 18.5 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 7 11 7a18.5 18.5 0 0 1-2.16 3.19M1 1l22 22" />
                  </svg>
                ) : (
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                    <path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7S1 12 1 12z" />
                    <circle cx="12" cy="12" r="3" />
                  </svg>
                )}
              </button>
            </div>
          </label>

          {error && <p className="acceso-error" role="alert">{error}</p>}

          <button type="submit" className="boton acceso-boton" disabled={enviando || !usuario || !clave}>
            {enviando ? 'Ingresando…' : 'Ingresar'}
          </button>
        </form>

        <p className="acceso-pie">Los agricultores usan la app móvil.</p>
      </section>
    </main>
  )
}
