import { useState } from 'react'
import { iniciarSesion } from '../api'
import Paisaje from './Paisaje'

export default function Acceso({ onIngreso }) {
  const [usuario, setUsuario] = useState('')
  const [clave, setClave] = useState('')
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  const entrar = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setError('')
    try {
      await iniciarSesion(usuario.trim(), clave)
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
            <h1 className="resumen-titulo" id="titulo-acceso">Panel del agrónomo</h1>
            <p className="resumen-sub">Ingresa con tu cuenta.</p>
          </div>
        </div>

        <form className="acceso-form" onSubmit={entrar}>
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
            <input
              type="password"
              value={clave}
              onChange={(e) => setClave(e.target.value)}
              autoComplete="current-password"
              required
            />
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
