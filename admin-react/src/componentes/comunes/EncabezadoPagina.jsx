import { formatearHora } from '../../lib/formato'
import Icono from './Icono'
import Paisaje from './Paisaje'

export default function EncabezadoPagina({
  titulo,
  subtitulo,
  kicker = 'Panel del agrónomo',
  actualizado,
  onActualizar,
}) {
  return (
    <header className="resumen-hero pagina-cab">
      <Paisaje />
      <div className="resumen-hero-texto">
        <p className="resumen-kicker">{kicker}</p>
        <h1 className="resumen-titulo pagina-titulo">{titulo}</h1>
        {subtitulo && <p className="resumen-sub pagina-sub">{subtitulo}</p>}
      </div>
      {onActualizar && (
        <div className="resumen-hero-acciones pagina-acciones">
          {actualizado && <span>Actualizado a las {formatearHora(actualizado)}</span>}
          <button type="button" className="boton" onClick={onActualizar}>
            <Icono nombre="actualizar" tamano={16} />
            Actualizar
          </button>
        </div>
      )}
    </header>
  )
}
