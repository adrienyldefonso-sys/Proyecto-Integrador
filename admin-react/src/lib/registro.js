// Reglas que se revisan en el navegador antes de enviar la solicitud de agrónomo.
// El servidor vuelve a revisar todo; aquí solo se evita un viaje innecesario.
export const TAMANO_CONSTANCIA = 5 * 1024 * 1024
export const EXTENSIONES_CONSTANCIA = ['pdf', 'jpg', 'jpeg', 'png']

// Devuelve el primer problema del formulario, o '' si está listo para enviarse
export function errorDeRegistro(datos) {
  if (!datos.usuario.trim()) return 'Escribe el usuario que usarás para entrar.'
  if (!datos.nombres.trim() || !datos.apellidos.trim()) return 'Escribe tus nombres y apellidos.'
  if (!/^\S+@\S+\.\S+$/.test(datos.correo.trim())) return 'Escribe un correo válido.'
  if (!/^\d{5,8}$/.test(datos.cip.trim())) return 'El CIP debe tener entre 5 y 8 números.'
  if (datos.clave.length < 8) return 'La contraseña debe tener al menos 8 caracteres.'
  if (datos.clave !== datos.confirmarClave) return 'Las contraseñas no coinciden.'
  if (!datos.constancia) return 'Adjunta tu constancia en PDF, JPG o PNG.'
  const extension = datos.constancia.name.split('.').pop().toLowerCase()
  if (!EXTENSIONES_CONSTANCIA.includes(extension)) return 'La constancia debe ser PDF, JPG o PNG.'
  if (datos.constancia.size > TAMANO_CONSTANCIA) return 'La constancia no puede pesar más de 5 MB.'
  if (!datos.declaracion) return 'Confirma que la información es veraz.'
  return ''
}
