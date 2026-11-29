// Qué ve cada rol en el panel. Cada cuenta solo entra a su apartado.
export const SECCIONES_AGRONOMO = [
  { vista: 'resumen', texto: 'Resumen general', icono: 'resumen' },
  { vista: 'alertas', texto: 'Alertas y ruta', icono: 'alerta' },
  { vista: 'parcelas', texto: 'Parcelas', icono: 'parcela' },
  { vista: 'revisiones', texto: 'Revisiones', icono: 'revisar' },
]

export const SECCIONES_ADMINISTRADOR = [
  { vista: 'administracion', texto: 'Resumen y accesos', icono: 'resumen' },
  { vista: 'brotes', texto: 'Vigilancia de brotes', icono: 'alerta' },
  { vista: 'equipo', texto: 'Equipo de agrónomos', icono: 'revisar' },
  { vista: 'comunicados', texto: 'Comunicados', icono: 'hoja' },
  { vista: 'usuarios', texto: 'Usuarios', icono: 'persona' },
]

export const LEMA_ROL = {
  agronomo: 'Panel del agrónomo',
  administrador: 'Panel del administrador',
}

const INICIO_ROL = { agronomo: 'resumen', administrador: 'administracion' }

// Devuelve el rol de la sesión, o null si la cuenta no entra al panel
export function rolDeSesion(sesion) {
  if (sesion?.es_administrador) return 'administrador'
  if (sesion?.es_agronomo) return 'agronomo'
  return null
}

// Si la dirección pide una pantalla de otro rol, se muestra la inicial de su rol
export function vistaParaRol(rol, vista) {
  const secciones = rol === 'administrador' ? SECCIONES_ADMINISTRADOR : SECCIONES_AGRONOMO
  return secciones.some((seccion) => seccion.vista === vista) ? vista : INICIO_ROL[rol]
}
