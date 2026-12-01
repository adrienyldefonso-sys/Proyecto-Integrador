import { useEffect, useState } from 'react'
import { nombreDeLugar } from '../lib/lugar'

// Nombre del lugar más cercano a un punto, con OpenStreetMap (Nominatim).
// Espera un momento para no pedir el nombre con cada pequeño movimiento del centro.
export function useLugar(centro) {
  const clave = centro ? `${centro.latitud.toFixed(4)},${centro.longitud.toFixed(4)}` : null
  const [lugar, setLugar] = useState({ estado: 'inactivo', nombre: null })

  useEffect(() => {
    if (!clave) return undefined
    const [latitud, longitud] = clave.split(',')
    const controlador = new AbortController()
    const temporizador = setTimeout(async () => {
      setLugar({ estado: 'cargando', nombre: null })
      try {
        const url =
          'https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=12&accept-language=es' +
          `&lat=${latitud}&lon=${longitud}`
        const respuesta = await fetch(url, { signal: controlador.signal })
        if (!respuesta.ok) throw new Error(`Nominatim ${respuesta.status}`)
        setLugar({ estado: 'listo', nombre: nombreDeLugar(await respuesta.json()) })
      } catch (fallo) {
        if (fallo.name !== 'AbortError') setLugar({ estado: 'error', nombre: null })
      }
    }, 700)
    return () => {
      clearTimeout(temporizador)
      controlador.abort()
    }
  }, [clave])

  return clave ? lugar : { estado: 'inactivo', nombre: null }
}
