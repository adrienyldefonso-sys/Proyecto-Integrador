import { useState } from 'react'
import { iniciarSesion } from '../../lib/api'
import ArteAcceso from './ArteAcceso'
import Flecha from '../../componentes/comunes/Flecha'
import Marca from '../../componentes/comunes/Marca'
import RegistroAgronomo from './RegistroAgronomo'

const OPCIONES = [
  { clave: 'agronomo', titulo: 'Agrónomo', detalle: 'Revisiones y alertas' },
  { clave: 'administrador', titulo: 'Administrador', detalle: 'Cuentas y auditoría' },
]

const TEXTOS = {
  ingresar: {
    paso: '01',
    kicker: 'Acceso al panel',
    antes: 'Vuelve a mirar',
    resaltado: 'tus chakras',
    sub: 'Entra con tu cuenta para revisar diagnósticos, alertas y parcelas.',
  },
  registro: {
    paso: '02',
    kicker: 'Solicitud de agrónomo',
    antes: 'Súmate al',
    resaltado: 'equipo de campo',
    sub: 'Registra tus datos y tu constancia. Un administrador valida tu cuenta antes de darte acceso.',
  },
}

const PESTANAS = [
  ['ingresar', 'Iniciar sesión'],
  ['registro', 'Solicitar acceso'],
]

function IconoRol({ clave }) {
  if (clave === 'administrador') {
    return (
      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z" />
        <path d="M9 12l2 2 4-4" />
      </svg>
    )
  }
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M5 19c0-8 5-13 14-14-1 9-6 14-14 14z" />
      <path d="M5 19l7-7" />
    </svg>
  )
}

export default function Acceso({ onIngreso }) {
  const [modo, setModo] = useState('ingresar')
  const [usuario, setUsuario] = useState('')
  const [clave, setClave] = useState('')
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [verClave, setVerClave] = useState(false)
  const [como, setComo] = useState('agronomo')

  const texto = TEXTOS[modo]

  const cambiarModo = (nuevo) => {
    setModo(nuevo)
    setError('')
  }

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
    <main className="ingreso">
      <section className="ingreso-panel" aria-labelledby="titulo-ingreso">
        <header className="ingreso-cabecera">
          <Marca tamano={36} lema="Monitoreo fitosanitario" />
          <span className="ingreso-pastilla">¿Agricultor? Usa la app móvil</span>
        </header>

        <div className="ingreso-cuerpo">
          <p className="ingreso-kicker">
            <span>{texto.paso}</span>
            {texto.kicker}
          </p>
          <h1 className="ingreso-titulo" id="titulo-ingreso" key={modo}>
            {texto.antes}{' '}
            <em className="ingreso-resaltado">
              {texto.resaltado}
              <svg className="ingreso-trazo" viewBox="0 0 200 12" preserveAspectRatio="none" aria-hidden="true">
                <path d="M3 9 C 50 3, 120 2, 197 6" />
              </svg>
            </em>
            .
          </h1>
          <p className="ingreso-sub">{texto.sub}</p>

          <div className="ingreso-pestanas" role="tablist" aria-label="Elige qué quieres hacer">
            {PESTANAS.map(([valor, etiqueta]) => (
              <button
                key={valor}
                type="button"
                role="tab"
                aria-selected={modo === valor}
                className={`ingreso-pestana${modo === valor ? ' activa' : ''}`}
                onClick={() => cambiarModo(valor)}
              >
                {etiqueta}
              </button>
            ))}
          </div>

          {modo === 'registro' ? (
            <RegistroAgronomo onVolver={() => cambiarModo('ingresar')} />
          ) : (
            <form className="ingreso-form" onSubmit={entrar}>
              <fieldset className="ingreso-roles">
                <legend className="ingreso-leyenda">Inicia como</legend>
                <div className="ingreso-roles-lista">
                  {OPCIONES.map((opcion) => (
                    <button
                      key={opcion.clave}
                      type="button"
                      className={`ingreso-rol${como === opcion.clave ? ' activo' : ''}`}
                      aria-pressed={como === opcion.clave}
                      onClick={() => {
                        setComo(opcion.clave)
                        setError('')
                      }}
                    >
                      <span className="ingreso-rol-icono">
                        <IconoRol clave={opcion.clave} />
                      </span>
                      <span className="ingreso-rol-texto">
                        <strong>{opcion.titulo}</strong>
                        <small>{opcion.detalle}</small>
                      </span>
                    </button>
                  ))}
                </div>
              </fieldset>

              <label className="campo">
                <span>Usuario</span>
                <input
                  value={usuario}
                  onChange={(e) => setUsuario(e.target.value)}
                  autoComplete="username"
                  placeholder="tu.usuario"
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
                    placeholder="••••••••"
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

              {error && <p className="ingreso-error" role="alert">{error}</p>}

              <button type="submit" className="boton ingreso-boton" disabled={enviando || !usuario || !clave}>
                {enviando ? 'Ingresando…' : (
                  <>
                    Ingresar al panel <Flecha />
                  </>
                )}
              </button>

              <p className="ingreso-nota">
                ¿Eres agrónomo y aún no tienes cuenta?{' '}
                <button type="button" className="enlace-acceso" onClick={() => cambiarModo('registro')}>
                  Solicita tu acceso
                </button>
              </p>
            </form>
          )}
        </div>

        <footer className="ingreso-pie">
          <span>© 2026 OjoDChakra</span>
          <span>Monitoreo de tizón en papa</span>
        </footer>
      </section>

      <ArteAcceso />
    </main>
  )
}
