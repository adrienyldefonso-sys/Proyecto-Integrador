import { useState } from 'react'
import {
  cambiarEstadoAgronomo,
  desbloquearAcceso,
  obtenerAgronomos,
  obtenerAuditoria,
  obtenerBloqueos,
  obtenerBrotes,
  obtenerResumenAdmin,
  obtenerSolicitudes,
  urlAuditoriaCsv,
} from '../../lib/api'
import { formatearHora, textoRelativo } from '../../lib/formato'
import { useCarga } from '../../hooks/useCarga'
import EncabezadoPagina from '../../componentes/comunes/EncabezadoPagina'
import ErrorCarga from '../../componentes/comunes/ErrorCarga'
import EstadoVacio from '../../componentes/comunes/EstadoVacio'
import Esqueleto from '../../componentes/comunes/Esqueleto'
import Insignia from '../../componentes/comunes/Insignia'
import Icono from '../../componentes/comunes/Icono'
import Comunicados from './Comunicados'
import RendimientoEquipo from './RendimientoEquipo'
import Solicitudes from './Solicitudes'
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
  COMUNICADO_ELIMINADO: 'Comunicado eliminado',
  REGISTRO_AGRONOMO: 'Solicitud de agrónomo recibida',
  SOLICITUD_APROBADA: 'Agrónomo aprobado',
  SOLICITUD_RECHAZADA: 'Solicitud de agrónomo rechazada',
}
const ACCIONES_CONOCIDAS = Object.keys(ETIQUETAS_ACCION)
const ACCIONES_DE_ACCESO_FALLIDO = ['LOGIN_FALLIDO', 'LOGIN_BLOQUEADO', 'LOGIN_RECHAZADO']
const FILTROS_VACIOS = { accion: '', desde: '', hasta: '' }

const etiquetaAccion = (clave) => ETIQUETAS_ACCION[clave] ?? clave

const TARJETAS_RESUMEN = [
  { clave: 'bloqueos_activos', etiqueta: 'Cuentas bloqueadas ahora', tono: 'alta' },
  { clave: 'fallos_ultimas_24h', etiqueta: 'Contraseñas incorrectas (24 h)', tono: 'media' },
  { clave: 'revisiones_vencidas', etiqueta: 'Revisiones de más de 48 h', tono: 'alta' },
  { clave: 'parcelas_sin_ubicacion', etiqueta: 'Parcelas sin ubicación', tono: 'media' },
  { clave: 'diagnosticos_sin_parcela', etiqueta: 'Diagnósticos sin parcela', tono: 'media' },
  { clave: 'agronomos_activos', etiqueta: 'Agrónomos activos' },
  { clave: 'solicitudes_pendientes', etiqueta: 'Solicitudes de agrónomos pendientes', tono: 'media' },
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
            {cuenta.solicitud_estado === 'PENDIENTE' && (
              <Insignia tono="media" texto="Pendiente de aprobación" />
            )}
            {cuenta.solicitud_estado === 'RECHAZADA' && <Insignia tono="alta" texto="Solicitud rechazada" />}
            {!cuenta.solicitud_estado || cuenta.solicitud_estado === 'APROBADA' ? (
              <>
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
              </>
            ) : null}
          </div>
        </div>
      ))}
    </section>
  )
}

// Tipos de evento para filtrar la actividad. Cada tipo tiene su icono y su color.
const TIPOS_ACTIVIDAD = [
  { clave: 'todas', etiqueta: 'Todas', acciones: null },
  { clave: 'fallidos', etiqueta: 'Accesos fallidos', acciones: ACCIONES_DE_ACCESO_FALLIDO, icono: 'alerta', tono: 'alta' },
  { clave: 'accesos', etiqueta: 'Inicios y cierres', acciones: ['LOGIN_OK', 'LOGOUT'], icono: 'ok', tono: 'ok' },
  {
    clave: 'cuentas',
    etiqueta: 'Cuentas',
    acciones: [
      'CUENTA_ESTADO',
      'CUENTA_CERRAR_SESIONES',
      'BLOQUEO_DESBLOQUEADO',
      'AGRONOMO_ESTADO',
      'REGISTRO_AGRONOMO',
      'SOLICITUD_APROBADA',
      'SOLICITUD_RECHAZADA',
    ],
    icono: 'persona',
    tono: 'neutro',
  },
  {
    clave: 'contenido',
    etiqueta: 'Contenido',
    acciones: [
      'PARCELA_CREADA',
      'PARCELA_EDITADA',
      'DIAGNOSTICO_EDITADO',
      'COMUNICADO_CREADO',
      'COMUNICADO_DESACTIVADO',
      'COMUNICADO_ELIMINADO',
    ],
    icono: 'hoja',
    tono: 'terracota',
  },
]

// Icono y color de una acción, según su tipo
function tipoDeAccion(accion) {
  return TIPOS_ACTIVIDAD.find((tipo) => tipo.acciones?.includes(accion)) ?? { icono: 'reloj', tono: 'neutro' }
}

// Agrupa los eventos por día, en el orden en que llegan (del más nuevo al más viejo)
function agruparPorDia(eventos) {
  const grupos = []
  eventos.forEach((evento) => {
    const dia = new Date(evento.fecha).toLocaleDateString('es-PE', { weekday: 'long', day: 'numeric', month: 'long' })
    const ultimo = grupos[grupos.length - 1]
    if (ultimo?.dia === dia) ultimo.eventos.push(evento)
    else grupos.push({ dia, eventos: [evento] })
  })
  return grupos
}

function horaDe(iso) {
  return new Date(iso).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' })
}

function Actividad() {
  const [filtros, setFiltros] = useState(FILTROS_VACIOS)
  const [tipo, setTipo] = useState('todas')
  const auditoria = useCarga(() => obtenerAuditoria(filtros), [filtros.accion, filtros.desde, filtros.hasta])
  const todos = auditoria.datos?.eventos ?? []
  const seleccionado = TIPOS_ACTIVIDAD.find((item) => item.clave === tipo) ?? TIPOS_ACTIVIDAD[0]
  const eventos = seleccionado.acciones
    ? todos.filter((evento) => seleccionado.acciones.includes(evento.accion))
    : todos
  const grupos = agruparPorDia(eventos)
  const fallidos = todos.filter((evento) => ACCIONES_DE_ACCESO_FALLIDO.includes(evento.accion)).length
  const hayFiltros = filtros.accion || filtros.desde || filtros.hasta

  const cambiar = (campo) => (evento) => setFiltros((previo) => ({ ...previo, [campo]: evento.target.value }))

  return (
    <section className="tarjeta-panel admin-bloque admin-bloque-ancho" aria-labelledby="titulo-actividad">
      <div className="admin-cabecera-bloque">
        <div>
          <h3 className="titulo-seccion" id="titulo-actividad">Actividad reciente</h3>
          <p className="muted">Quién entró, qué cambió y cuándo. Lo más nuevo va primero.</p>
        </div>
        <a className="boton secundario" href={urlAuditoriaCsv(filtros)} download="auditoria.csv">
          Exportar CSV
        </a>
      </div>

      <div className="actividad-resumen" aria-label="Resumen de la actividad">
        <span>
          <strong>{todos.length}</strong> eventos{todos.length >= 200 ? ' (los 200 más recientes)' : ''}
        </span>
        <span className={fallidos > 0 ? 'actividad-alerta' : undefined}>
          <strong>{fallidos}</strong> accesos fallidos
        </span>
      </div>

      <div className="actividad-categorias" role="group" aria-label="Tipo de evento">
        {TIPOS_ACTIVIDAD.map((item) => (
          <button
            key={item.clave}
            type="button"
            className={`segmento-btn${tipo === item.clave ? ' activa' : ''}`}
            aria-pressed={tipo === item.clave}
            onClick={() => setTipo(item.clave)}
          >
            {item.etiqueta}
          </button>
        ))}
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
        <ErrorCarga error={auditoria.error} titulo="No se pudo cargar la actividad" onReintentar={auditoria.recargar} />
      )}
      {!auditoria.error && auditoria.cargando && <Esqueleto alto="56px" radio="12px" />}
      {!auditoria.error && !auditoria.cargando && eventos.length === 0 && (
        <EstadoVacio icono="reloj" titulo="Sin eventos con estos filtros">
          Prueba con otro tipo, otra acción o un rango de fechas.
        </EstadoVacio>
      )}

      {!auditoria.cargando &&
        grupos.map((grupo) => (
          <div key={grupo.dia} className="actividad-dia">
            <h4 className="actividad-dia-titulo">{grupo.dia}</h4>
            <ul className="actividad-lista">
              {grupo.eventos.map((evento) => {
                const { icono, tono } = tipoDeAccion(evento.accion)
                return (
                  <li key={evento.id} className={`actividad-item actividad-tono-${tono}`}>
                    <span className="actividad-icono">
                      <Icono nombre={icono} tamano={16} />
                    </span>
                    <div className="actividad-texto">
                      <p className="parcela-nombre">
                        {etiquetaAccion(evento.accion)}
                        {evento.usuario ? ` · @${evento.usuario}` : ''}
                      </p>
                      <p className="parcela-meta">{evento.detalle || evento.entidad}</p>
                    </div>
                    <div className="actividad-meta">
                      <span className="parcela-meta">{horaDe(evento.fecha)}</span>
                      <Insignia
                        tono={ACCIONES_DE_ACCESO_FALLIDO.includes(evento.accion) ? 'alta' : 'neutro'}
                        texto={evento.ip || evento.origen}
                      />
                    </div>
                  </li>
                )
              })}
            </ul>
          </div>
        ))}
    </section>
  )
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

// Cabecera de cada apartado. Solo muestra el botón Actualizar si el apartado lo pasa.
function Cabecera({ seccion, actualizado, onActualizar }) {
  const { titulo, subtitulo } = CABECERAS[seccion]
  return (
    <EncabezadoPagina
      titulo={titulo}
      subtitulo={subtitulo}
      kicker="Panel del administrador"
      actualizado={actualizado}
      onActualizar={onActualizar}
    />
  )
}

// Cada apartado pide solo los datos que muestra. Así no se hacen peticiones de los demás
// apartados ni sus recargas automáticas.
function VistaResumen() {
  const resumen = useCarga(obtenerResumenAdmin, [], { refrescoMs: 60000 })
  const bloqueos = useCarga(obtenerBloqueos, [], { refrescoMs: 60000 })
  const agronomos = useCarga(obtenerAgronomos, [])
  const [pestana, setPestana] = useState('cuentas')

  const recargarTodo = () => {
    resumen.recargar()
    bloqueos.recargar()
    agronomos.recargar()
  }

  return (
    <>
      <Cabecera seccion="administracion" actualizado={resumen.actualizado} onActualizar={recargarTodo} />
      {resumen.error ? (
        <ErrorCarga error={resumen.error} titulo="No se pudo cargar el resumen" onReintentar={resumen.recargar} />
      ) : (
        <>
          {resumen.datos ? <Indicadores resumen={resumen.datos} /> : <Esqueleto alto="96px" radio="16px" />}
          <div className="resumen-pestanas" role="tablist" aria-label="Apartados del resumen">
            {[
              ['cuentas', 'Cuentas y accesos'],
              ['actividad', 'Actividad'],
            ].map(([valor, etiqueta]) => (
              <button
                key={valor}
                type="button"
                role="tab"
                aria-selected={pestana === valor}
                className={`resumen-pestana${pestana === valor ? ' activa' : ''}`}
                onClick={() => setPestana(valor)}
              >
                {etiqueta}
              </button>
            ))}
          </div>
          {pestana === 'cuentas' ? (
            <div className="admin-grid-dos">
              <Bloqueos bloqueos={bloqueos} onCambio={() => { bloqueos.recargar(); resumen.recargar() }} />
              <Agronomos agronomos={agronomos} onCambio={agronomos.recargar} />
            </div>
          ) : (
            <Actividad />
          )}
        </>
      )}
    </>
  )
}

function VistaBrotes() {
  const [filtros, setFiltros] = useState({ dias: 14, km: 1 })
  const brotes = useCarga(() => obtenerBrotes(filtros), [filtros.dias, filtros.km], { refrescoMs: 60000 })
  return (
    <>
      <Cabecera seccion="brotes" actualizado={brotes.actualizado} onActualizar={brotes.recargar} />
      <VigilanciaBrotes brotes={brotes} filtros={filtros} onFiltros={setFiltros} />
    </>
  )
}

function VistaEquipo() {
  const solicitudes = useCarga(() => obtenerSolicitudes('PENDIENTE'), [], { refrescoMs: 60000 })
  return (
    <>
      <Cabecera seccion="equipo" actualizado={solicitudes.actualizado} onActualizar={solicitudes.recargar} />
      <Solicitudes solicitudes={solicitudes} />
      <RendimientoEquipo />
    </>
  )
}

function VistaComunicados() {
  // Los focos que se ofrecen para centrar una zona: el periodo y la distancia por defecto de la vigilancia
  const brotes = useCarga(() => obtenerBrotes(), [], { refrescoMs: 60000 })
  return (
    <>
      <Cabecera seccion="comunicados" />
      <Comunicados focos={brotes.datos?.focos ?? []} />
    </>
  )
}

export default function Administracion({ seccion = 'administracion' }) {
  if (seccion === 'brotes') return <VistaBrotes />
  if (seccion === 'equipo') return <VistaEquipo />
  if (seccion === 'comunicados') return <VistaComunicados />
  return <VistaResumen />
}
