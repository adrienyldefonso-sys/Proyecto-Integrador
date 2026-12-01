import { useMemo } from 'react'
import { useLugar } from '../../hooks/useLugar'
import { COLOR_OTROS, colorDeAgricultores, resumenZona } from '../../lib/zona'
import EstadoVacio from '../comunes/EstadoVacio'
import MapaLeaflet from './MapaLeaflet'

function textoDeLugar(lugar) {
  if (lugar.estado === 'cargando') return 'Buscando el nombre del lugar…'
  if (lugar.estado === 'error') return 'No se pudo obtener el nombre del lugar (revisa la conexión).'
  if (lugar.estado === 'listo') return lugar.nombre ? `Lugar: ${lugar.nombre}` : 'Lugar sin nombre en el mapa'
  return ''
}

// Mapa de las parcelas registradas: cada punto es una parcela, coloreada por agricultor.
// Un clic en el mapa o en una parcela fija el centro de la zona del aviso.
export default function MapaZona({ parcelas, nombres, centro, radioKm, onElegir }) {
  const lugar = useLugar(centro)
  const colores = useMemo(() => colorDeAgricultores(parcelas), [parcelas])
  const marcadores = useMemo(
    () =>
      parcelas.map((parcela) => ({
        id: parcela.id,
        latitud: parcela.latitud,
        longitud: parcela.longitud,
        color: colores.get(parcela.usuario_id),
        titulo: `${parcela.nombre} · ${nombres.get(parcela.usuario_id) ?? 'Agricultor'}`,
      })),
    [parcelas, nombres, colores],
  )

  if (parcelas.length === 0) {
    return (
      <EstadoVacio icono="parcela" titulo="Sin parcelas con ubicación">
        Cuando los agricultores registren parcelas con coordenadas, aparecerán aquí.
      </EstadoVacio>
    )
  }

  const resumen = resumenZona(parcelas, centro, radioKm)
  const leyenda = [...colores.entries()]
    .filter(([, color]) => color !== COLOR_OTROS)
    .map(([usuarioId, color]) => ({ nombre: nombres.get(usuarioId) ?? 'Agricultor', color }))
  if ([...colores.values()].includes(COLOR_OTROS)) {
    leyenda.push({ nombre: 'Otros agricultores', color: COLOR_OTROS })
  }

  let texto = 'Haz clic en el mapa o en una parcela para elegir el centro de la zona.'
  if (centro && radioKm > 0) {
    texto = `Llega a ${resumen.agricultores} agricultores (${resumen.parcelas} parcelas) dentro de ${radioKm} km.`
  } else if (centro) {
    texto = 'Indica el radio en km para ver cuántos agricultores llegarían.'
  }

  return (
    <figure className="mapa-zona">
      <MapaLeaflet marcadores={marcadores} centro={centro} radioKm={radioKm} onElegir={onElegir} />
      <div className="mapa-leyenda">
        <p className="mapa-leyenda-titulo">Parcelas por agricultor</p>
        <ul className="leyenda-grafico leyenda-fila">
          {leyenda.map((item) => (
            <li key={item.color}>
              <span className="punto-color" style={{ background: item.color }} aria-hidden="true" />
              {item.nombre}
            </li>
          ))}
        </ul>
        <p className="mapa-leyenda-nota">
          Círculo punteado: zona de envío. Círculo blanco pequeño: centro de la zona. Haz clic para moverlo.
        </p>
      </div>
      {centro && <p className="mapa-zona-lugar">{textoDeLugar(lugar)}</p>}
      <figcaption className="muted">{texto}</figcaption>
    </figure>
  )
}
