import { useState } from 'react'
import {
  cambiarEstadoAgronomo,
  desbloquearAcceso,
  obtenerAgronomos,
  obtenerAuditoria,
  obtenerBloqueos,
  obtenerBrotes,
  obtenerResumenAdmin,
  urlAuditoriaCsv,
} from '../api'
import { formatearHora, textoRelativo } from '../formato'
import { useCarga } from '../hooks/useCarga'
import EncabezadoPagina from './EncabezadoPagina'
import ErrorCarga from './ErrorCarga'
import EstadoVacio from './EstadoVacio'
import Esqueleto from './Esqueleto'
import Insignia from './Insignia'
import Comunicados from './Comunicados'
import RendimientoEquipo from './RendimientoEquipo'
import VigilanciaBrotes from './VigilanciaBrotes'

const ETIQUETAS_ACCION = {
  LOGIN_OK: 'Inicio de sesión',
  LOGIN_FALLIDO: 'Contraseña incorrecta',
  LOGIN_BLOQUEADO: 'Intento con cuenta bloqueada',
  LOGIN_RECHAZADO: 'Sin acceso al panel',
  LOGOUT: 'Cierre de sesión',
  CUENTA_ESTADO: 'Cuenta activada o desactivada',
  CUENTA_CERRAR_SESIONES: 'Sesiones de la app cerradas',
  BLOQUEO_DESBLOQUEADO: 'Acceso desbloqueado',
  AGRONOMO_ESTADO: 'Agrónomo activado o desactivado',
  PARCELA_CREADA: 'Parcela creada',
  PARCELA_EDITADA: 'Parcela editada',
  DIAGNOSTICO_EDITADO: 'Diagnóstico corregido',
  COMUNICADO_CREADO: 'Comunicado enviado',
  COMUNICADO_DESACTIVADO: 'Comunicado desactivado',
}
const ACCIONES_CONOCIDAS = Object.keys(ETIQUETAS_ACCION)
const ACCIONES_DE_ACCESO_FALLIDO = ['LOGIN_FALLIDO', 'LOGIN_BLOQUEADO', 'LOGIN_RECHAZADO']
const FILTROS_VACIOS = { accion: '', desde: '', hasta: '' }

const etiquetaAccion = (clave) => ETIQUETAS_ACCION[clave] ?? clave

function fechaHora(iso) {
  return new Date(iso).toLocaleString('es-PE', { dateStyle: 'short', timeStyle: 'short' })
}

const TARJETAS_RESUMEN = [
  { clave: 'bloqueos_activos', etiqueta: 'Cuentas bloqueadas ahora', tono: 'alta' },
  { clave: 'fallos_ultimas_24h', etiqueta: 'Contraseñas incorrectas (24 h)', tono: 'media' },
  { clave: 'revisiones_vencidas', etiqueta: 'Revisiones de más de 48 h', tono: 'alta' },
  { clave: 'parcelas_sin_ubicacion', etiqueta: 'Parcelas sin ubicación', tono: 'media' },
  { clave: 'diagnosticos_sin_parcela', etiqueta: 'Diagnósticos sin parcela', tono: 'media' },
  { clave: 'agronomos_activos', etiqueta: 'Agrónomos activos' },
  { clave: 'agricultores_activos', etiqueta: 'Agricultores activos' },
  { clave: 'agricultores_desactivados', etiqueta: 'Agricultores desactivados' },
  { clave: 'sesiones_moviles_vigentes', etiqueta: 'Sesiones de la app vigentes' },
]

function Indicadores({ resumen }) {
  return (
    <section className="kpis" aria-label="Indicadores del sistema">
      {TARJETAS_RESUMEN.map(({ clave, etiqueta, tono }) => {
        const valor = resumen[clave]
        const alerta = tono && valor > 0 ? tono : null
        return (
          <article key={clave} className={`kpi${alerta ? ` kpi-${alerta}` : ''}`}>
            <div>
              <p className="kpi-etiqueta">{etiqueta}</p>
              <p className="kpi-valor">{valor}</p>
            </div>
          </article>
        )
      })}
    </section>
  )
}

function Bloqueos({ bloqueos, onCambio }) {
  const [enviando, setEnviando] = useState(null)
  const [aviso, setAviso] = useState(null)

  const desbloquear = async (usuario) => {
    setEnviando(usuario)
    setAviso(null)
    try {
      await desbloquearAcceso(usuario)
      setAviso({ tono: 'ok', texto: `Acceso de @${usuario} desbloqueado.` })
      onCambio()
    } catch (error) {
      setAviso({ tono: 'error', texto: error.message })
    } finally {
      setEnviando(null)
    }
  }

  return (
    <section className="tarjeta-panel admin-bloque" aria-labelledby="titulo-bloqueos">
      <h3 className="titulo-seccion" id="titulo-bloqueos">Cuentas bloqueadas</h3>
      <p className="muted">Tres contraseñas incorrectas bloquean el acceso durante 5 minutos.</p>
      {aviso && <p className={`admin-aviso ${aviso.tono}`} role="status">{aviso.texto}</p>}

      {bloqueos.error && (
        <ErrorCarga
          error={bloqueos.error}
          titulo="No se pudieron cargar los bloqueos"
          onReintentar={bloqueos.recargar}
        />
      )}
      {!bloqueos.error && bloqueos.cargando && <Esqueleto alto="56px" radio="12px" />}
      {!bloqueos.error && bloqueos.datos?.length === 0 && (
        <EstadoVacio icono="ok" titulo="Ninguna cuenta bloqueada">
          Cuando alguien falle tres veces, aparecerá aquí.
        </EstadoVacio>
      )}
      {bloqueos.datos?.map((bloqueo) => (
        <div key={bloqueo.usuario} className="admin-fila">
          <div className="admin-evento">
            <p className="parcela-nombre">@{bloqueo.usuario}</p>
            <p className="parcela-meta">
              Último fallo {bloqueo.ultimo_fallo ? textoRelativo(bloqueo.ultimo_fallo) : 'sin fecha'}
              {bloqueo.ip ? ` · desde ${bloqueo.ip}` : ''}
            </p>
            <p className="parcela-meta">Se libera a las {formatearHora(new Date(bloqueo.bloqueado_hasta))}</p>
          </div>
          <button
            type="button"
            className="boton secundario"
            disabled={enviando === bloqueo.usuario}
            onClick={() => desbloquear(bloqueo.usuario)}
          >
            Desbloquear
          </button>
        </div>
      ))}
    </section>
  )
}

function Agronomos({ agronomos, onCambio }) {
  const [enviando, setEnviando] = useState(null)
  const [aviso, setAviso] = useState(null)

  const cambiar = async (cuenta) => {
    setEnviando(cuenta.id)
    setAviso(null)
    try {
      await cambiarEstadoAgronomo(cuenta.id, !cuenta.activo)
      setAviso({ tono: 'ok', texto: `@${cuenta.usuario} ${cuenta.activo ? 'desactivado' : 'activado'}.` })
      onCambio()
    } catch (error) {
      setAviso({ tono: 'error', texto: error.message })
    } finally {
      setEnviando(null)
    }
  }

  return (
    <section className="tarjeta-panel admin-bloque" aria-labelledby="titulo-agronomos">
      <h3 className="titulo-seccion" id="titulo-agronomos">Agrónomos</h3>
      <p className="muted">Un agrónomo desactivado pierde el acceso al panel de inmediato.</p>
      {aviso && <p className={`admin-aviso ${aviso.tono}`} role="status">{aviso.texto}</p>}

      {agronomos.error && (
        <ErrorCarga
          error={agronomos.error}
          titulo="No se pudieron cargar los agrónomos"
          onReintentar={agronomos.recargar}
        />
      )}
      {!agronomos.error && agronomos.cargando && <Esqueleto alto="56px" radio="12px" />}
      {!agronomos.error && agronomos.datos?.length === 0 && (
        <EstadoVacio icono="persona" titulo="No hay agrónomos registrados" />
      )}
      {agronomos.datos?.map((cuenta) => (
        <div key={cuenta.id} className="admin-fila">
          <div className="admin-evento">
            <p className="parcela-nombre">{cuenta.nombre || cuenta.usuario}</p>
            <p className="parcela-meta">
              @{cuenta.usuario} · último acceso {cuenta.ultimo_acceso ? textoRelativo(cuenta.ultimo_acceso) : 'nunca'}
              {' · '}{cuenta.revisiones} revisiones
            </p>
          </div>
          <div className="admin-evento-derecha">
            <Insignia tono={cuenta.activo ? 'ok' : 'neutro'} texto={cuenta.activo ? 'Activo' : 'Desactivado'} />
            <button
              type="button"
              className={cuenta.activo ? 'boton secundario peligro' : 'boton secundario'}
              disabled={enviando === cuenta.id || (cuenta.es_yo && cuenta.activo)}
              onClick={() => cambiar(cuenta)}
              title={cuenta.es_yo && cuenta.activo ? 'No puedes desactivar tu propia cuenta' : undefined}
            >
              {cuenta.activo ? 'Desactivar' : 'Activar'}
            </button>
          </div>
        </div>
      ))}
    </section>
  )
}

function Auditoria() {
  const [filtros, setFiltros] = useState(FILTROS_VACIOS)
  const auditoria = useCarga(() => obtenerAuditoria(filtros), [filtros.accion, filtros.desde, filtros.hasta])
  const eventos = auditoria.datos?.eventos ?? []
  const hayFiltros = filtros.accion || filtros.desde || filtros.hasta

  const cambiar = (campo) => (evento) =>
    setFiltros((previo) => ({ ...previo, [campo]: evento.target.value }))

  return (
    <section className="tarjeta-panel admin-bloque admin-bloque-ancho" aria-labelledby="titulo-auditoria">
      <div className="admin-cabecera-bloque">
        <h3 className="titulo-seccion" id="titulo-auditoria">Auditoría</h3>
        <a className="boton secundario" href={urlAuditoriaCsv(filtros)} download="auditoria.csv">
          Exportar CSV
        </a>
      </div>

      <div className="admin-filtros">
        <label>
          Acción
          <select value={filtros.accion} onChange={cambiar('accion')}>
            <option value="">Todas</option>
            {(auditoria.datos?.acciones ?? ACCIONES_CONOCIDAS).map((accion) => (
              <option key={accion} value={accion}>{etiquetaAccion(accion)}</option>
            ))}
          </select>
        </label>
        <label>
          Desde
          <input type="date" value={filtros.desde} onChange={cambiar('desde')} />
        </label>
        <label>
          Hasta
          <input type="date" value={filtros.hasta} onChange={cambiar('hasta')} />
        </label>
        <button
          type="button"
          className="boton secundario"
          disabled={!hayFiltros}
          onClick={() => setFiltros(FILTROS_VACIOS)}
        >
          Limpiar filtros
        </button>
      </div>

      {auditoria.error && (
        <ErrorCarga
          error={auditoria.error}
          titulo="No se pudo cargar la auditoría"
          onReintentar={auditoria.recargar}
        />
      )}
      {!auditoria.error && auditoria.cargando && <Esqueleto alto="56px" radio="12px" />}
      {!auditoria.error && !auditoria.cargando && eventos.length === 0 && (
        <EstadoVacio icono="reloj" titulo="Sin eventos con estos filtros">
          Prueba con otra acción o un rango de fechas distinto.
        </EstadoVacio>
      )}

      {!auditoria.cargando &&
        eventos.map((evento) => (
          <div key={evento.id} className="admin-fila">
            <div className="admin-evento">
              <p className="parcela-nombre">
                {etiquetaAccion(evento.accion)}
                {evento.usuario ? ` · @${evento.usuario}` : ''}
              </p>
              <p className="parcela-meta">{evento.detalle || evento.entidad}</p>
            </div>
            <div className="admin-evento-derecha">
              <Insignia
                tono={ACCIONES_DE_ACCESO_FALLIDO.includes(evento.accion) ? 'alta' : 'neutro'}
                texto={evento.ip || evento.origen}
              />
              <span className="parcela-meta">{fechaHora(evento.fecha)}</span>
            </div>
          </div>
        ))}

      {!auditoria.cargando && eventos.length >= 200 && (
        <p className="muted">Se muestran los 200 eventos más recientes. Exporta el CSV para ver más.</p>
      )}
    </section>
  )
}

export default function Administracion({ seccion = 'administracion' }) {
  const resumen = useCarga(obtenerResumenAdmin, [], { refrescoMs: 60000 })
  const bloqueos = useCarga(obtenerBloqueos, [], { refrescoMs: 60000 })
  const agronomos = useCarga(obtenerAgronomos, [])
  const [filtrosBrotes, setFiltrosBrotes] = useState({ dias: 14, km: 1 })
  const brotes = useCarga(
    () => obtenerBrotes(filtrosBrotes),
    [filtrosBrotes.dias, filtrosBrotes.km],
    { refrescoMs: 60000 },
  )

  const recargarTodo = () => {
    resumen.recargar()
    bloqueos.recargar()
    agronomos.recargar()
    brotes.recargar()
  }

  const CABECERAS = {
    administracion: {
      titulo: 'Resumen y accesos',
      subtitulo: 'Indicadores del sistema, cuentas bloqueadas, agrónomos y auditoría.',
    },
    brotes: {
      titulo: 'Vigilancia de brotes',
      subtitulo: 'Parcelas con tizón tardío cercanas entre sí, por periodo y distancia.',
    },
    equipo: {
      titulo: 'Equipo de agrónomos',
      subtitulo: 'Revisiones de cada agrónomo y cuánto tarda en responder.',
    },
    comunicados: {
      titulo: 'Comunicados a agricultores',
      subtitulo: 'Avisos que llegan a la app como notificación, para todos o para una zona.',
    },
  }
  const { titulo, subtitulo } = CABECERAS[seccion] ?? CABECERAS.administracion
  const fuente = seccion === 'brotes' ? brotes : resumen

  const cabecera = (
    <EncabezadoPagina
      titulo={titulo}
      subtitulo={subtitulo}
      kicker="Panel del administrador"
      actualizado={fuente.actualizado}
      onActualizar={recargarTodo}
    />
  )

  if (seccion === 'brotes') {
    return (
      <>
        {cabecera}
        <VigilanciaBrotes brotes={brotes} filtros={filtrosBrotes} onFiltros={setFiltrosBrotes} />
      </>
    )
  }

  if (seccion === 'equipo') {
    return (
      <>
        {cabecera}
        <RendimientoEquipo />
      </>
    )
  }

  if (seccion === 'comunicados') {
    return (
      <>
        {cabecera}
        <Comunicados focos={brotes.datos?.focos ?? []} />
      </>
    )
  }

  if (resumen.error) {
    return (
      <>
        {cabecera}
        <ErrorCarga
          error={resumen.error}
          titulo="No se pudo cargar el resumen"
          onReintentar={resumen.recargar}
        />
      </>
    )
  }

  return (
    <>
      {cabecera}
      {resumen.datos ? <Indicadores resumen={resumen.datos} /> : <Esqueleto alto="96px" radio="16px" />}
      <div className="admin-grid-dos">
        <Bloqueos bloqueos={bloqueos} onCambio={() => { bloqueos.recargar(); resumen.recargar() }} />
        <Agronomos agronomos={agronomos} onCambio={agronomos.recargar} />
      </div>
      <Auditoria />
    </>
  )
}
