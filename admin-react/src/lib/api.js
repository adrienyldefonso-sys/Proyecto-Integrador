export class ErrorApi extends Error {
  constructor(estado, mensaje) {
    super(mensaje)
    this.estado = estado
  }
}

export const esSinAcceso = (error) => error?.estado === 401 || error?.estado === 403

async function pedir(ruta) {
  let respuesta
  try {
    respuesta = await fetch(ruta, {
      credentials: 'same-origin',
      headers: { Accept: 'application/json' },
    })
  } catch {
    throw new ErrorApi(0, 'No se pudo conectar con el servidor. Revisa que Django esté corriendo.')
  }

  if (!respuesta.ok) {
    let mensaje = 'No se pudo completar la consulta.'
    try {
      const cuerpo = await respuesta.json()
      if (typeof cuerpo.detail === 'string') mensaje = cuerpo.detail
      else if (cuerpo.desde || cuerpo.hasta) mensaje = 'Revisa las fechas del filtro.'
    } catch {
      // La respuesta no era JSON: se deja el mensaje general
    }
    throw new ErrorApi(respuesta.status, mensaje)
  }
  return respuesta.json()
}

export const obtenerParcelas = () => pedir('/api/parcelas/')

export function obtenerHistorial(parcelaId, { desde = '', hasta = '' } = {}) {
  const parametros = new URLSearchParams()
  if (desde) parametros.set('desde', desde)
  if (hasta) parametros.set('hasta', hasta)
  const consulta = parametros.toString()
  return pedir(`/api/parcelas/${parcelaId}/historial/${consulta ? `?${consulta}` : ''}`)
}

export const obtenerAlertas = () => pedir('/api/alertas/')

export const obtenerSesion = () => pedir('/api/sesion/')

export const obtenerMetricas = () => pedir('/api/metricas/')

export const obtenerRevisiones = (estado = 'pendientes') =>
  pedir(`/api/revisiones/?estado=${encodeURIComponent(estado)}`)

function obtenerCookie(nombre) {
  const coincidencia = document.cookie.split('; ').find((c) => c.startsWith(`${nombre}=`))
  return coincidencia ? decodeURIComponent(coincidencia.split('=')[1]) : ''
}

function mensajeDeError(cuerpo) {
  if (typeof cuerpo.detail === 'string') return cuerpo.detail
  const primero = Object.values(cuerpo).flat()[0]
  return typeof primero === 'string' ? primero : 'No se pudo guardar el cambio.'
}

// Envía un cuerpo ya preparado (JSON o formulario). Django exige el token CSRF en los cambios.
async function enviarCuerpo(ruta, cuerpo, cabeceras = {}) {
  let respuesta
  try {
    respuesta = await fetch(ruta, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { Accept: 'application/json', 'X-CSRFToken': obtenerCookie('csrftoken'), ...cabeceras },
      body: cuerpo,
    })
  } catch {
    throw new ErrorApi(0, 'No se pudo conectar con el servidor. Revisa que Django esté corriendo.')
  }
  const datos = await respuesta.json().catch(() => ({}))
  if (!respuesta.ok) throw new ErrorApi(respuesta.status, mensajeDeError(datos))
  return datos
}

// Envía un cambio en JSON
async function enviarJson(ruta, datos) {
  return enviarCuerpo(ruta, JSON.stringify(datos), { 'Content-Type': 'application/json' })
}

// Envía la decisión del agrónomo sobre un diagnóstico.
export const decidirRevision = (diagnosticoId, datos) =>
  enviarJson(`/api/diagnosticos/${diagnosticoId}/revision/`, datos)

export const obtenerUsuarios = () => pedir('/api/usuarios/')

export const obtenerUsuario = (id) => pedir(`/api/usuarios/${encodeURIComponent(id)}/`)

export const cambiarEstadoUsuario = (id, activo) =>
  enviarJson(`/api/usuarios/${encodeURIComponent(id)}/estado/`, { activo })

export const cerrarSesionesUsuario = (id) =>
  enviarJson(`/api/usuarios/${encodeURIComponent(id)}/cerrar-sesiones/`, {})

// Inicio de sesión del panel: el servidor limita los intentos y solo acepta agrónomos
export const iniciarSesion = (usuario, clave, como) =>
  enviarJson('/api/login/', { usuario, clave, como })

export const cerrarSesion = () => enviarJson('/api/logout/', {})

// Solicitud de acceso de un agrónomo. Va en formulario porque incluye la constancia.
export const registrarAgronomo = (formulario) => enviarCuerpo('/api/registro/agronomo/', formulario)

// ---- Funciones del administrador ----

function consultaAuditoria({ accion = '', desde = '', hasta = '' } = {}) {
  const parametros = new URLSearchParams()
  if (accion) parametros.set('accion', accion)
  if (desde) parametros.set('desde', desde)
  if (hasta) parametros.set('hasta', hasta)
  const texto = parametros.toString()
  return texto ? `?${texto}` : ''
}

export const obtenerResumenAdmin = () => pedir('/api/administracion/resumen/')

export const obtenerBloqueos = () => pedir('/api/administracion/bloqueos/')

export const desbloquearAcceso = (usuario) =>
  enviarJson(`/api/administracion/bloqueos/${encodeURIComponent(usuario)}/desbloquear/`, {})

export const obtenerAuditoria = (filtros) =>
  pedir(`/api/administracion/auditoria/${consultaAuditoria(filtros)}`)

export const urlAuditoriaCsv = (filtros) =>
  `/api/administracion/auditoria.csv${consultaAuditoria(filtros)}`

export const obtenerAgronomos = () => pedir('/api/administracion/agronomos/')

export const cambiarEstadoAgronomo = (id, activo) =>
  enviarJson(`/api/administracion/agronomos/${encodeURIComponent(id)}/estado/`, { activo })

// Vigilancia de brotes, rendimiento del equipo y comunicados a los agricultores
export const obtenerBrotes = ({ dias = 14, km = 1, minimo = 2 } = {}) =>
  pedir(`/api/administracion/brotes/?${new URLSearchParams({ dias, km, minimo })}`)

export const obtenerRendimiento = (dias = 30) =>
  pedir(`/api/administracion/rendimiento/?${new URLSearchParams({ dias })}`)

export const obtenerComunicados = () => pedir('/api/administracion/comunicados/')

// Parcelas con ubicación de todos los agricultores, para el mapa de zonas
export const obtenerParcelasMapa = () => pedir('/api/administracion/parcelas/')

export const crearComunicado = (datos) => enviarJson('/api/administracion/comunicados/', datos)

// Solicitudes de agrónomos: el administrador las aprueba o rechaza
export const obtenerSolicitudes = (estado = 'PENDIENTE') =>
  pedir(`/api/administracion/solicitudes/?estado=${encodeURIComponent(estado)}`)

export const aprobarSolicitud = (id) =>
  enviarJson(`/api/administracion/solicitudes/${encodeURIComponent(id)}/aprobar/`, {})

export const rechazarSolicitud = (id, motivo) =>
  enviarJson(`/api/administracion/solicitudes/${encodeURIComponent(id)}/rechazar/`, { motivo })

export const urlConstancia = (id) => `/api/administracion/solicitudes/${encodeURIComponent(id)}/constancia/`

export const desactivarComunicado = (id) =>
  enviarJson(`/api/administracion/comunicados/${encodeURIComponent(id)}/desactivar/`, {})

// Borra un recurso de la API (DELETE). Una respuesta correcta no trae cuerpo.
async function borrar(ruta) {
  let respuesta
  try {
    respuesta = await fetch(ruta, {
      method: 'DELETE',
      credentials: 'same-origin',
      headers: { Accept: 'application/json', 'X-CSRFToken': obtenerCookie('csrftoken') },
    })
  } catch {
    throw new ErrorApi(0, 'No se pudo conectar con el servidor. Revisa que Django esté corriendo.')
  }
  if (!respuesta.ok) {
    let mensaje = 'No se pudo borrar.'
    try {
      const cuerpo = await respuesta.json()
      if (typeof cuerpo.detail === 'string') mensaje = cuerpo.detail
    } catch {
      // La respuesta no era JSON: se deja el mensaje general
    }
    throw new ErrorApi(respuesta.status, mensaje)
  }
}

export const eliminarComunicado = (id) => borrar(`/api/administracion/comunicados/${encodeURIComponent(id)}/`)

