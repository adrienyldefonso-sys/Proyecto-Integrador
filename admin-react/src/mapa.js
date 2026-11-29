// Colores de las parcelas en el mapa: según el nivel del foco al que pertenecen.
export const COLOR_MAPA = { ALTA: 'var(--alta)', MEDIA: 'var(--media)', SIN_FOCO: 'var(--neutro)' }

// Proyección plana de parcelas para dibujarlas en un SVG. Función pura.
// Corrige la longitud según la latitud para que las distancias se vean proporcionadas.
export function proyectar(puntos, ancho = 360, alto = 260, margen = 26) {
  if (puntos.length === 0) return []

  const lats = puntos.map((punto) => punto.latitud)
  const lons = puntos.map((punto) => punto.longitud)
  const minLat = Math.min(...lats)
  const maxLat = Math.max(...lats)
  const minLon = Math.min(...lons)
  const maxLon = Math.max(...lons)

  const factorLon = Math.cos(((minLat + maxLat) / 2) * (Math.PI / 180))
  const anchoGeo = (maxLon - minLon) * factorLon
  const altoGeo = maxLat - minLat

  const areaAncho = ancho - 2 * margen
  const areaAlto = alto - 2 * margen
  // Un eje sin extensión (un solo punto, o todos alineados) no limita la escala.
  const porAncho = anchoGeo > 0 ? areaAncho / anchoGeo : Infinity
  const porAlto = altoGeo > 0 ? areaAlto / altoGeo : Infinity
  const menor = Math.min(porAncho, porAlto)
  const escala = Number.isFinite(menor) ? menor : 0
  const inicioX = margen + (areaAncho - anchoGeo * escala) / 2
  const inicioY = margen + (areaAlto - altoGeo * escala) / 2

  return puntos.map((punto) => ({
    ...punto,
    x: inicioX + (punto.longitud - minLon) * factorLon * escala,
    y: inicioY + (maxLat - punto.latitud) * escala,
  }))
}
