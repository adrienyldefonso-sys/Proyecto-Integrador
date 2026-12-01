import { useState } from 'react'
import { aprobarSolicitud, rechazarSolicitud, urlConstancia } from '../../lib/api'
import { formatearFecha, textoRelativo } from '../../lib/formato'
import EstadoVacio from '../../componentes/comunes/EstadoVacio'
import ErrorCarga from '../../componentes/comunes/ErrorCarga'
import Esqueleto from '../../componentes/comunes/Esqueleto'
import Icono from '../../componentes/comunes/Icono'

const MOTIVO_MINIMO = 5

const nombreCompleto = (solicitud) => `${solicitud.nombres} ${solicitud.apellidos}`.trim() || solicitud.usuario

function iniciales(solicitud) {
  const partes = [solicitud.nombres, solicitud.apellidos].map((texto) => texto.trim()).filter(Boolean)
  const letras = partes.map((texto) => texto[0]).join('') || solicitud.usuario[0] || '?'
  return letras.slice(0, 2).toUpperCase()
}

// Solicitudes de agrónomos pendientes: el administrador revisa la constancia y decide
export default function Solicitudes({ solicitudes }) {
  const [enviando, setEnviando] = useState(null)
  const [rechazando, setRechazando] = useState(null)
  const [motivo, setMotivo] = useState('')
  const [aviso, setAviso] = useState(null)

  const total = solicitudes.datos?.length ?? 0

  const aprobar = async (solicitud) => {
    setEnviando(solicitud.id)
    setAviso(null)
    try {
      await aprobarSolicitud(solicitud.id)
      setAviso({ tono: 'ok', texto: `${nombreCompleto(solicitud)} (@${solicitud.usuario}) ya puede entrar al panel.` })
      solicitudes.recargar()
    } catch (error) {
      setAviso({ tono: 'error', texto: error.message })
    } finally {
      setEnviando(null)
    }
  }

  const rechazar = async (solicitud) => {
    setEnviando(solicitud.id)
    setAviso(null)
    try {
      await rechazarSolicitud(solicitud.id, motivo.trim())
      setAviso({ tono: 'error', texto: `Solicitud de @${solicitud.usuario} rechazada. Verá el motivo al intentar entrar.` })
      setRechazando(null)
      setMotivo('')
      solicitudes.recargar()
    } catch (error) {
      setAviso({ tono: 'error', texto: error.message })
    } finally {
      setEnviando(null)
    }
  }

  const cancelarRechazo = () => {
    setRechazando(null)
    setMotivo('')
  }

  return (
    <section className="tarjeta-panel admin-bloque solicitudes" aria-labelledby="titulo-solicitudes">
      <header className="solicitudes-cabecera">
        <div>
          <p className="solicitudes-kicker">Nuevas cuentas</p>
          <h3 className="solicitudes-titulo" id="titulo-solicitudes">
            Solicitudes de <em>agrónomos</em>
          </h3>
          <p className="muted">
            Revisa la constancia y aprueba o rechaza cada solicitud. Mientras no se apruebe, la cuenta no entra al panel.
          </p>
        </div>
        {solicitudes.datos && (
          <span className={`solicitudes-contador${total > 0 ? ' con-pendientes' : ''}`}>
            <strong>{total}</strong>
            {total === 1 ? 'pendiente' : 'pendientes'}
          </span>
        )}
      </header>

      {aviso && (
        <p className={`solicitudes-aviso ${aviso.tono}`} role="status">
          <Icono nombre={aviso.tono === 'ok' ? 'ok' : 'alerta'} tamano={18} />
          <span>{aviso.texto}</span>
          <button type="button" className="solicitudes-aviso-cerrar" onClick={() => setAviso(null)} aria-label="Cerrar aviso">
            ×
          </button>
        </p>
      )}

      {solicitudes.error && (
        <ErrorCarga
          error={solicitudes.error}
          titulo="No se pudieron cargar las solicitudes"
          onReintentar={solicitudes.recargar}
        />
      )}
      {!solicitudes.error && solicitudes.cargando && <Esqueleto alto="160px" radio="16px" />}
      {!solicitudes.error && total === 0 && solicitudes.datos && (
        <EstadoVacio icono="persona" titulo="No hay solicitudes pendientes">
          Cuando un agrónomo pida acceso desde la pantalla de inicio, aparecerá aquí.
        </EstadoVacio>
      )}

      {total > 0 && (
        <ul className="solicitudes-lista">
          {solicitudes.datos.map((solicitud) => {
            const ocupado = enviando === solicitud.id
            const abierto = rechazando === solicitud.id
            return (
              <li key={solicitud.id} className={`solicitud-tarjeta${abierto ? ' rechazando' : ''}`}>
                <div className="solicitud-encabezado">
                  <span className="solicitud-avatar" aria-hidden="true">
                    {iniciales(solicitud)}
                  </span>
                  <div className="solicitud-identidad">
                    <p className="solicitud-nombre">{nombreCompleto(solicitud)}</p>
                    <p className="solicitud-usuario">
                      @{solicitud.usuario} · {solicitud.correo}
                    </p>
                  </div>
                  <span className="solicitud-tiempo" title={formatearFecha(solicitud.creada)}>
                    <Icono nombre="reloj" tamano={14} />
                    {textoRelativo(solicitud.creada)}
                  </span>
                </div>

                <dl className="solicitud-datos">
                  <div>
                    <dt>CIP</dt>
                    <dd>{solicitud.cip}</dd>
                  </div>
                  <div>
                    <dt>Especialidad</dt>
                    <dd>{solicitud.especialidad || 'No indicada'}</dd>
                  </div>
                  <div>
                    <dt>Enviada</dt>
                    <dd>{formatearFecha(solicitud.creada)}</dd>
                  </div>
                </dl>

                {abierto ? (
                  <div className="solicitud-rechazo">
                    <label className="campo">
                      <span>Motivo del rechazo (lo verá el agrónomo)</span>
                      <textarea
                        rows={2}
                        maxLength={300}
                        value={motivo}
                        onChange={(evento) => setMotivo(evento.target.value)}
                        placeholder="Ej.: la constancia no se puede leer"
                        autoFocus
                      />
                    </label>
                    <div className="solicitud-acciones">
                      <button type="button" className="boton secundario" disabled={ocupado} onClick={cancelarRechazo}>
                        Cancelar
                      </button>
                      <button
                        type="button"
                        className="boton solicitud-rechazar-confirmar"
                        disabled={ocupado || motivo.trim().length < MOTIVO_MINIMO}
                        onClick={() => rechazar(solicitud)}
                      >
                        {ocupado ? 'Rechazando…' : 'Confirmar rechazo'}
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="solicitud-pie">
                    <a
                      className="solicitud-constancia"
                      href={urlConstancia(solicitud.id)}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <Icono nombre="imagen" tamano={18} />
                      Ver constancia
                      <Icono nombre="externo" tamano={14} />
                    </a>
                    <div className="solicitud-acciones">
                      <button
                        type="button"
                        className="boton secundario peligro"
                        disabled={ocupado}
                        onClick={() => {
                          setRechazando(solicitud.id)
                          setMotivo('')
                          setAviso(null)
                        }}
                      >
                        Rechazar
                      </button>
                      <button type="button" className="boton" disabled={ocupado} onClick={() => aprobar(solicitud)}>
                        <Icono nombre="ok" tamano={18} />
                        {ocupado ? 'Aprobando…' : 'Aprobar'}
                      </button>
                    </div>
                  </div>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
