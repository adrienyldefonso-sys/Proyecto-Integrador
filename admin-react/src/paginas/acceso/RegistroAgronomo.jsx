import { useState } from 'react'
import { registrarAgronomo } from '../../lib/api'
import { errorDeRegistro } from '../../lib/registro'
import Flecha from '../../componentes/comunes/Flecha'

const VACIO = {
  usuario: '',
  nombres: '',
  apellidos: '',
  correo: '',
  cip: '',
  especialidad: '',
  clave: '',
  confirmarClave: '',
  declaracion: false,
}

const tamanoLegible = (bytes) =>
  bytes >= 1024 * 1024 ? `${(bytes / 1024 / 1024).toFixed(1)} MB` : `${Math.max(1, Math.round(bytes / 1024))} KB`

function AvisoEspera() {
  return (
    <div className="ingreso-espera">
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <circle cx="12" cy="12" r="9" />
        <path d="M12 7v5l3 2" />
      </svg>
      <p>
        <strong>La revisión suele tardar unos 5 minutos.</strong> Un administrador valida tu CIP y tu constancia antes de
        activar la cuenta.
      </p>
    </div>
  )
}

// Formulario para pedir acceso como agrónomo. La cuenta se activa cuando un administrador la aprueba.
export default function RegistroAgronomo({ onVolver }) {
  const [datos, setDatos] = useState(VACIO)
  const [constancia, setConstancia] = useState(null)
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [enviada, setEnviada] = useState(false)

  const cambiar = (campo) => (evento) => {
    const valor = evento.target.type === 'checkbox' ? evento.target.checked : evento.target.value
    setDatos((previo) => ({ ...previo, [campo]: valor }))
  }

  const enviar = async (evento) => {
    evento.preventDefault()
    const problema = errorDeRegistro({ ...datos, constancia })
    if (problema) {
      setError(problema)
      return
    }
    setEnviando(true)
    setError('')
    const formulario = new FormData()
    formulario.append('usuario', datos.usuario.trim())
    formulario.append('nombres', datos.nombres.trim())
    formulario.append('apellidos', datos.apellidos.trim())
    formulario.append('correo', datos.correo.trim())
    formulario.append('cip', datos.cip.trim())
    formulario.append('especialidad', datos.especialidad.trim())
    formulario.append('clave', datos.clave)
    formulario.append('confirmar_clave', datos.confirmarClave)
    formulario.append('declaracion', 'true')
    formulario.append('constancia', constancia)
    try {
      await registrarAgronomo(formulario)
      setEnviada(true)
    } catch (fallo) {
      setError(fallo.message)
    } finally {
      setEnviando(false)
    }
  }

  if (enviada) {
    return (
      <div className="ingreso-exito" role="status">
        <span className="ingreso-exito-icono">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M5 12.5l4.5 4.5L19 7.5" />
          </svg>
        </span>
        <h2>Solicitud enviada</h2>
        <p>
          Un administrador revisará tu constancia. <strong>Normalmente demora unos 5 minutos.</strong> Cuando la apruebe,
          entra con el usuario <strong>@{datos.usuario.trim()}</strong> y la contraseña que registraste.
        </p>
        <button type="button" className="boton ingreso-boton" onClick={onVolver}>
          Ir a iniciar sesión <Flecha />
        </button>
      </div>
    )
  }

  return (
    <form className="ingreso-form" onSubmit={enviar} noValidate>
      <AvisoEspera />

      <fieldset className="ingreso-grupo">
        <legend className="ingreso-leyenda">
          <span>A</span> Tu cuenta
        </legend>
        <label className="campo">
          <span>Usuario</span>
          <input value={datos.usuario} onChange={cambiar('usuario')} autoComplete="username" placeholder="lucia.perez" />
        </label>
        <div className="campo-fila">
          <label className="campo">
            <span>Nombres</span>
            <input value={datos.nombres} onChange={cambiar('nombres')} autoComplete="given-name" />
          </label>
          <label className="campo">
            <span>Apellidos</span>
            <input value={datos.apellidos} onChange={cambiar('apellidos')} autoComplete="family-name" />
          </label>
        </div>
        <label className="campo">
          <span>Correo</span>
          <input
            type="email"
            value={datos.correo}
            onChange={cambiar('correo')}
            autoComplete="email"
            placeholder="nombre@correo.com"
          />
        </label>
      </fieldset>

      <fieldset className="ingreso-grupo">
        <legend className="ingreso-leyenda">
          <span>B</span> Credencial profesional
        </legend>
        <div className="campo-fila">
          <label className="campo">
            <span>N.º de colegiatura CIP</span>
            <input inputMode="numeric" value={datos.cip} onChange={cambiar('cip')} placeholder="123456" />
          </label>
          <label className="campo">
            <span>
              Especialidad <em className="campo-opcional">opcional</em>
            </span>
            <input value={datos.especialidad} onChange={cambiar('especialidad')} placeholder="Fitopatología" />
          </label>
        </div>
        <label className={`ingreso-archivo${constancia ? ' con-archivo' : ''}`}>
          <input
            type="file"
            className="sr-only"
            accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
            onChange={(evento) => setConstancia(evento.target.files?.[0] ?? null)}
          />
          <span className="ingreso-archivo-icono">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              {constancia ? (
                <>
                  <path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z" />
                  <path d="M14 3v6h6M9 15l2 2 4-4" />
                </>
              ) : (
                <path d="M12 16V4M7 9l5-5 5 5M4 16v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3" />
              )}
            </svg>
          </span>
          <span className="ingreso-archivo-texto">
            <strong>{constancia ? constancia.name : 'Sube tu constancia del colegio profesional'}</strong>
            <small>
              {constancia ? `${tamanoLegible(constancia.size)} · haz clic para cambiarla` : 'PDF, JPG o PNG de hasta 5 MB'}
            </small>
          </span>
        </label>
      </fieldset>

      <fieldset className="ingreso-grupo">
        <legend className="ingreso-leyenda">
          <span>C</span> Seguridad
        </legend>
        <div className="campo-fila">
          <label className="campo">
            <span>Contraseña</span>
            <input type="password" value={datos.clave} onChange={cambiar('clave')} autoComplete="new-password" />
          </label>
          <label className="campo">
            <span>Repite la contraseña</span>
            <input
              type="password"
              value={datos.confirmarClave}
              onChange={cambiar('confirmarClave')}
              autoComplete="new-password"
            />
          </label>
        </div>
        <small className="campo-ayuda">Al menos 8 caracteres, que no se parezca a tu usuario ni a tu correo.</small>
      </fieldset>

      <label className="registro-declaracion">
        <input type="checkbox" checked={datos.declaracion} onChange={cambiar('declaracion')} />
        <span>Declaro que la información de esta solicitud es veraz.</span>
      </label>

      {error && <p className="ingreso-error" role="alert">{error}</p>}

      <button type="submit" className="boton ingreso-boton" disabled={enviando}>
        {enviando ? 'Enviando…' : (
          <>
            Enviar solicitud <Flecha />
          </>
        )}
      </button>
      <p className="ingreso-nota">
        ¿Ya tienes una cuenta aprobada?{' '}
        <button type="button" className="enlace-acceso" onClick={onVolver}>
          Inicia sesión
        </button>
      </p>
    </form>
  )
}
