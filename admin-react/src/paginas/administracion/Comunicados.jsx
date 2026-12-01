import { useMemo, useState } from 'react'
import { crearComunicado, desactivarComunicado, eliminarComunicado, obtenerComunicados, obtenerParcelasMapa } from '../../lib/api'
import { textoRelativo } from '../../lib/formato'
import { useCarga } from '../../hooks/useCarga'
import EstadoVacio from '../../componentes/comunes/EstadoVacio'
import ErrorCarga from '../../componentes/comunes/ErrorCarga'
import Esqueleto from '../../componentes/comunes/Esqueleto'
import Insignia from '../../componentes/comunes/Insignia'
import MapaZona from '../../componentes/mapas/MapaZona'

const TITULO_MAX = 120
const MENSAJE_MAX = 500
const FORMULARIO_VACIO = {
  titulo: '',
  mensaje: '',
  alcance: 'TODOS',
  focoId: '',
  latitud: '',
  longitud: '',
  radio: '2',
}

function descripcionAlcance(aviso) {
  return aviso.alcance === 'TODOS' ? 'Todos los agricultores' : `Zona de ${aviso.radio_km} km`
}

export default function Comunicados({ focos }) {
  const lista = useCarga(() => obtenerComunicados(), [], { refrescoMs: 60000 })
  const parcelasMapa = useCarga(obtenerParcelasMapa, [])
  const nombres = useMemo(
    () => new Map((parcelasMapa.datos ?? []).map((parcela) => [parcela.usuario_id, parcela.agricultor])),
    [parcelasMapa.datos],
  )
  const [formulario, setFormulario] = useState(FORMULARIO_VACIO)
  const [enviando, setEnviando] = useState(false)
  const [error, setError] = useState('')
  const [confirmacion, setConfirmacion] = useState('')

  const cambiar = (cambios) => setFormulario((previo) => ({ ...previo, ...cambios }))

  // Al elegir un foco, la zona se centra en sus coordenadas
  const elegirFoco = (id) => {
    const foco = focos.find((item) => String(item.id) === id)
    if (!foco) return cambiar({ focoId: '' })
    cambiar({ focoId: id, latitud: String(foco.latitud), longitud: String(foco.longitud) })
  }

  // Centro de la zona: lo escrito en latitud y longitud, si son números válidos
  const centro =
    formulario.latitud !== '' && formulario.longitud !== '' &&
    Number.isFinite(Number(formulario.latitud)) && Number.isFinite(Number(formulario.longitud))
      ? { latitud: Number(formulario.latitud), longitud: Number(formulario.longitud) }
      : null

  // Un clic en el mapa o en una parcela fija el centro de la zona
  const elegirZona = (latitud, longitud) =>
    cambiar({ latitud: latitud.toFixed(5), longitud: longitud.toFixed(5), focoId: '' })

  const titulo = formulario.titulo.trim()
  const mensaje = formulario.mensaje.trim()
  const zonaCompleta = centro !== null && Number(formulario.radio) > 0
  const puedeEnviar =
    titulo.length > 0 &&
    titulo.length <= TITULO_MAX &&
    mensaje.length > 0 &&
    mensaje.length <= MENSAJE_MAX &&
    (formulario.alcance === 'TODOS' || zonaCompleta) &&
    !enviando

  const enviar = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setError('')
    setConfirmacion('')
    const datos = { titulo, mensaje, alcance: formulario.alcance }
    if (formulario.alcance === 'ZONA') {
      datos.latitud = Number(formulario.latitud)
      datos.longitud = Number(formulario.longitud)
      datos.radio_km = Number(formulario.radio)
    }
    try {
      await crearComunicado(datos)
      setFormulario(FORMULARIO_VACIO)
      setConfirmacion(
        'Aviso guardado. Cada app lo recibe como notificación en su siguiente sincronización, con conexión.',
      )
      lista.recargar()
    } catch (fallo) {
      setError(fallo.message)
    } finally {
      setEnviando(false)
    }
  }

  const desactivar = async (id) => {
    setError('')
    try {
      await desactivarComunicado(id)
      lista.recargar()
    } catch (fallo) {
      setError(fallo.message)
    }
  }

  const eliminar = async (aviso) => {
    if (!window.confirm(`¿Borrar el aviso "${aviso.titulo}"? No se puede recuperar.`)) return
    setError('')
    try {
      await eliminarComunicado(aviso.id)
      lista.recargar()
    } catch (fallo) {
      setError(fallo.message)
    }
  }

  return (
    <section className="tarjeta-panel admin-bloque admin-bloque-ancho" aria-labelledby="titulo-comunicados">
      <div className="admin-cabecera-bloque">
        <div>
          <h3 className="titulo-seccion" id="titulo-comunicados">Comunicados a agricultores</h3>
          <p className="muted">Avisos que llegan como notificación a la app, para todos o para una zona.</p>
        </div>
      </div>

      <div className="admin-grid-dos">
        <form className="comunicado-form" onSubmit={enviar}>
          <label className="campo">
            <span>Título</span>
            <input
              value={formulario.titulo}
              maxLength={TITULO_MAX}
              onChange={(evento) => cambiar({ titulo: evento.target.value })}
              placeholder="Ej. Revisa tus lotes por tizón"
            />
          </label>

          <label className="campo">
            <span>Mensaje</span>
            <textarea
              rows={4}
              value={formulario.mensaje}
              maxLength={MENSAJE_MAX}
              onChange={(evento) => cambiar({ mensaje: evento.target.value })}
            />
            <p className="campo-ayuda">{formulario.mensaje.length} de {MENSAJE_MAX} caracteres</p>
          </label>

          <div className="campo">
            <span id="etiqueta-alcance">¿A quién llega?</span>
            <div className="segmentos" role="group" aria-labelledby="etiqueta-alcance">
              {[
                ['TODOS', 'Todos'],
                ['ZONA', 'Una zona'],
              ].map(([valor, etiqueta]) => (
                <button
                  key={valor}
                  type="button"
                  className={`segmento-btn${formulario.alcance === valor ? ' activa' : ''}`}
                  aria-pressed={formulario.alcance === valor}
                  onClick={() => cambiar({ alcance: valor })}
                >
                  {etiqueta}
                </button>
              ))}
            </div>
          </div>

          {formulario.alcance === 'ZONA' && (
            <div className="campo-zona">
              {parcelasMapa.error ? (
                <ErrorCarga
                  error={parcelasMapa.error}
                  titulo="No se pudo cargar el mapa de parcelas"
                  onReintentar={parcelasMapa.recargar}
                />
              ) : parcelasMapa.datos ? (
                <MapaZona
                  parcelas={parcelasMapa.datos}
                  nombres={nombres}
                  centro={centro}
                  radioKm={Number(formulario.radio)}
                  onElegir={elegirZona}
                />
              ) : (
                <Esqueleto alto="260px" radio="14px" />
              )}
              {focos.length > 0 && (
                <label className="campo">
                  <span>Centrar en un foco</span>
                  <select value={formulario.focoId} onChange={(evento) => elegirFoco(evento.target.value)}>
                    <option value="">Elegir…</option>
                    {focos.map((foco) => (
                      <option key={foco.id} value={String(foco.id)}>
                        Foco {foco.id} · {foco.parcelas} parcelas
                      </option>
                    ))}
                  </select>
                </label>
              )}
              <div className="campo-fila">
                <label className="campo">
                  <span>Latitud</span>
                  <input
                    inputMode="decimal"
                    value={formulario.latitud}
                    onChange={(evento) => cambiar({ latitud: evento.target.value, focoId: '' })}
                  />
                </label>
                <label className="campo">
                  <span>Longitud</span>
                  <input
                    inputMode="decimal"
                    value={formulario.longitud}
                    onChange={(evento) => cambiar({ longitud: evento.target.value, focoId: '' })}
                  />
                </label>
                <label className="campo">
                  <span>Radio (km)</span>
                  <input
                    inputMode="decimal"
                    value={formulario.radio}
                    onChange={(evento) => cambiar({ radio: evento.target.value })}
                  />
                </label>
              </div>
              <p className="campo-ayuda">
                Llega a los agricultores con alguna parcela dentro de ese radio.
              </p>
            </div>
          )}

          {error && <p className="aviso-error" role="alert">{error}</p>}
          {confirmacion && <p className="aviso-exito" role="status">{confirmacion}</p>}

          <button type="submit" className="boton" disabled={!puedeEnviar}>
            {enviando ? 'Enviando…' : 'Enviar aviso'}
          </button>
        </form>

        <div>
          <h4 className="titulo-seccion">Avisos recientes</h4>
          {lista.error ? (
            <ErrorCarga error={lista.error} titulo="No se pudieron cargar los avisos" onReintentar={lista.recargar} />
          ) : !lista.datos ? (
            <Esqueleto alto="120px" radio="14px" />
          ) : lista.datos.length === 0 ? (
            <EstadoVacio icono="persona" titulo="Aún no hay avisos">
              Crea el primero con el formulario de la izquierda.
            </EstadoVacio>
          ) : (
            <ul className="comunicado-lista">
              {lista.datos.map((aviso) => (
                <li key={aviso.id} className={`comunicado-item${aviso.activo ? '' : ' inactivo'}`}>
                  <div className="foco-cabecera">
                    <strong>{aviso.titulo}</strong>
                    <Insignia tono={aviso.activo ? 'ok' : 'neutro'} texto={aviso.activo ? 'Activo' : 'Desactivado'} />
                  </div>
                  <p className="muted">{aviso.mensaje}</p>
                  <p className="foco-datos">
                    <span>{descripcionAlcance(aviso)}</span>
                    <span>{textoRelativo(aviso.creado)}</span>
                    {aviso.creado_por && <span>por {aviso.creado_por}</span>}
                  </p>
                  {aviso.activo ? (
                    <button type="button" className="boton secundario pequeno" onClick={() => desactivar(aviso.id)}>
                      Desactivar
                    </button>
                  ) : (
                    <button type="button" className="boton secundario pequeno peligro" onClick={() => eliminar(aviso)}>
                      Borrar
                    </button>
                  )}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </section>
  )
}
