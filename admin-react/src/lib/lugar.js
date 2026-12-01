// Nombre corto de un lugar a partir de la respuesta de Nominatim (OpenStreetMap):
// localidad o distrito, y región. Si la respuesta no trae dirección, usa el texto completo.
// Devuelve null cuando no hay nada que mostrar.
export function nombreDeLugar(respuesta) {
  const direccion = respuesta?.address ?? {}
  const local = [
    direccion.suburb,
    direccion.neighbourhood,
    direccion.village,
    direccion.town,
    direccion.city,
    direccion.municipality,
    direccion.county,
  ].find((valor) => valor)
  const partes = [...new Set([local, direccion.state].filter(Boolean))]
  if (partes.length > 0) return partes.join(', ')
  if (respuesta?.display_name) {
    return respuesta.display_name.split(',').slice(0, 2).map((parte) => parte.trim()).join(', ')
  }
  return null
}
