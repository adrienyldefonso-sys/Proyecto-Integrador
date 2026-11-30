// Cálculos del mapa de zonas de los comunicados. Funciones puras, sin dependencias.
// La regla es la misma que usa el servidor: una parcela llega si está a menos de radio_km del centro.

const RADIO_TIERRA_KM = 6371

// Distancia en kilómetros entre dos puntos (fórmula del semiverseno)
export function distanciaKm(lat1, lon1, lat2, lon2) {
  const radianes = (grados) => (grados * Math.PI) / 180
  const dLat = radianes(lat2 - lat1)
  const dLon = radianes(lon2 - lon1)
  const a =
    Math.sin(dLat / 2) ** 2 + Math.cos(radianes(lat1)) * Math.cos(radianes(lat2)) * Math.sin(dLon / 2) ** 2
  return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1, Math.sqrt(a)))
}

// Parcelas dentro del radio y cuántos agricultores distintos tienen alguna
export function resumenZona(parcelas, centro, radioKm) {
  if (!centro || !(radioKm > 0)) return { parcelas: 0, agricultores: 0 }
  const dentro = parcelas.filter(
    (parcela) => distanciaKm(centro.latitud, centro.longitud, parcela.latitud, parcela.longitud) <= radioKm,
  )
  return {
    parcelas: dentro.length,
    agricultores: new Set(dentro.map((parcela) => parcela.usuario_id)).size,
  }
}

// Paleta fija, en orden. Sin repetir colores: los agricultores que no caben en ella usan el color de "Otros".
export const PALETA_AGRICULTORES = ['#2f6b3a', '#b4532a', '#2b5f8a', '#8a6d1f', '#7a3e8f', '#1f7a7a']
export const COLOR_OTROS = '#8a8f87'

// Asigna un color a cada agricultor, en el orden en que aparecen sus parcelas
export function colorDeAgricultores(parcelas) {
  const orden = []
  parcelas.forEach((parcela) => {
    if (!orden.includes(parcela.usuario_id)) orden.push(parcela.usuario_id)
  })
  const colores = new Map()
  orden.forEach((usuarioId, indice) => {
    colores.set(usuarioId, indice < PALETA_AGRICULTORES.length ? PALETA_AGRICULTORES[indice] : COLOR_OTROS)
  })
  return colores
}
