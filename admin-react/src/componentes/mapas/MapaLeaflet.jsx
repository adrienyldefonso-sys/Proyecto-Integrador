import { useEffect, useRef, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { useTemaOscuro } from '../../hooks/useTemaOscuro'
import { zonaMasDensa } from '../../lib/vista'

// Mapas sin clave: calles de OpenStreetMap para el modo claro, y el mapa gris oscuro de Esri para el oscuro.
// En el oscuro, la capa de nombres (Reference) va encima del fondo para que se lean las ciudades y calles.
const ATRIBUCION = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
const ESRI = 'https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/'
const ATRIBUCION_ESRI = '&copy; <a href="https://www.esri.com">Esri</a>, HERE, Garmin, USGS, NGA'
const CAPAS = {
  claro: [{ url: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png', opciones: { maxZoom: 19, attribution: ATRIBUCION } }],
  oscuro: [
    {
      url: `${ESRI}World_Dark_Gray_Base/MapServer/tile/{z}/{y}/{x}`,
      opciones: { maxNativeZoom: 16, maxZoom: 19, attribution: ATRIBUCION_ESRI },
    },
    {
      url: `${ESRI}World_Dark_Gray_Reference/MapServer/tile/{z}/{y}/{x}`,
      opciones: { maxNativeZoom: 16, maxZoom: 19 },
    },
  ],
}
const ESTILOS = [
  ['automatico', 'Igual a la app'],
  ['claro', 'Claro'],
  ['oscuro', 'Oscuro'],
]

// Vista antes de tener puntos: Perú completo
const VISTA_INICIAL = { centro: [-9.19, -75.02], zoom: 5 }
// Vista de la primera carga: cerca de la zona con más parcelas (unos 25 km de ancho)
const ZOOM_CERCA = 12

// Mapa con calles (OpenStreetMap). Cada marcador: { latitud, longitud, titulo, color (hex) o clase (CSS) }.
// Un clic en el mapa o en un punto llama a onElegir(latitud, longitud). Si hay centro, dibuja la zona con su radio.
export default function MapaLeaflet({ marcadores, centro = null, radioKm = 0, onElegir }) {
  const oscuro = useTemaOscuro()
  const [estilo, setEstilo] = useState('automatico')
  const efectivo = estilo === 'automatico' ? (oscuro ? 'oscuro' : 'claro') : estilo

  const contenedorRef = useRef(null)
  const mapaRef = useRef(null)
  const capaRef = useRef(null)
  const capasBaseRef = useRef([])
  const centroRef = useRef(centro)
  const onElegirRef = useRef(onElegir)

  useEffect(() => {
    onElegirRef.current = onElegir
    centroRef.current = centro
  })

  // El mapa se crea una sola vez y se destruye al salir
  useEffect(() => {
    const mapa = L.map(contenedorRef.current).setView(VISTA_INICIAL.centro, VISTA_INICIAL.zoom)
    capaRef.current = L.layerGroup().addTo(mapa)
    mapa.on('click', (evento) => onElegirRef.current?.(evento.latlng.lat, evento.latlng.lng))
    mapaRef.current = mapa
    const ajuste = setTimeout(() => mapa.invalidateSize(), 0)
    return () => {
      clearTimeout(ajuste)
      mapa.remove()
      mapaRef.current = null
      capasBaseRef.current = []
    }
  }, [])

  // Fondo del mapa según el estilo: al cambiarlo se quitan las capas anteriores y se ponen las nuevas
  useEffect(() => {
    const mapa = mapaRef.current
    if (!mapa) return
    capasBaseRef.current.forEach((capa) => mapa.removeLayer(capa))
    capasBaseRef.current = CAPAS[efectivo].map(({ url, opciones }) => L.tileLayer(url, opciones).addTo(mapa))
  }, [efectivo])

  // Primera vista: si hay centro, se centra ahí; si no, en la zona con más parcelas
  useEffect(() => {
    const mapa = mapaRef.current
    if (!mapa) return
    const centroActual = centroRef.current
    if (centroActual) {
      mapa.invalidateSize()
      mapa.setView([centroActual.latitud, centroActual.longitud], ZOOM_CERCA)
    } else if (marcadores.length > 0) {
      const densa = zonaMasDensa(marcadores)
      mapa.invalidateSize()
      mapa.setView([densa.latitud, densa.longitud], ZOOM_CERCA)
    }
  }, [marcadores])

  // Puntos, zona y centro
  useEffect(() => {
    const capa = capaRef.current
    if (!capa) return
    capa.clearLayers()

    marcadores.forEach((marcador) => {
      L.circleMarker([marcador.latitud, marcador.longitud], {
        radius: 7,
        color: '#ffffff',
        weight: 2,
        fillOpacity: 1,
        fillColor: marcador.color,
        className: `mapa-punto${marcador.clase ? ` ${marcador.clase}` : ''}`,
      })
        .bindTooltip(marcador.titulo, { className: 'mapa-tooltip', direction: 'top', offset: [0, -6] })
        .on('click', (evento) => {
          L.DomEvent.stopPropagation(evento)
          onElegirRef.current?.(marcador.latitud, marcador.longitud)
        })
        .addTo(capa)
    })

    if (centro) {
      if (radioKm > 0) {
        L.circle([centro.latitud, centro.longitud], {
          radius: radioKm * 1000,
          className: 'mapa-zona-radio',
          interactive: false,
        }).addTo(capa)
      }
      L.circleMarker([centro.latitud, centro.longitud], {
        radius: 5,
        className: 'mapa-centro',
        interactive: false,
      }).addTo(capa)
    }
  }, [marcadores, centro, radioKm])

  const verTodas = () => {
    const mapa = mapaRef.current
    if (!mapa || marcadores.length === 0) return
    mapa.invalidateSize()
    const puntos = marcadores.map((marcador) => [marcador.latitud, marcador.longitud])
    if (puntos.length === 1) mapa.setView(puntos[0], ZOOM_CERCA)
    else mapa.fitBounds(puntos, { padding: [28, 28], maxZoom: 14 })
  }

  return (
    <div className={efectivo === 'oscuro' ? 'mapa-caja mapa-caja-oscuro' : 'mapa-caja'}>
      <div className="mapa-barra">
        <div className="segmentos" role="group" aria-label="Estilo del mapa">
          {ESTILOS.map(([valor, etiqueta]) => (
            <button
              key={valor}
              type="button"
              className={`segmento-btn${estilo === valor ? ' activa' : ''}`}
              aria-pressed={estilo === valor}
              onClick={() => setEstilo(valor)}
            >
              {etiqueta}
            </button>
          ))}
        </div>
        <button type="button" className="boton secundario pequeno" onClick={verTodas} disabled={marcadores.length === 0}>
          Ver todas las parcelas
        </button>
      </div>
      <div ref={contenedorRef} className="mapa-leaflet" role="region" aria-label="Mapa de parcelas" />
    </div>
  )
}
