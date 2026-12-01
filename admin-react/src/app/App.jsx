import { useEffect } from 'react'
import { cerrarSesion, obtenerRevisiones, obtenerSesion } from '../lib/api'
import Acceso from '../paginas/acceso/Acceso'
import Administracion from '../paginas/administracion/Administracion'
import BarraLateral from '../componentes/comunes/BarraLateral'
import ErrorCarga from '../componentes/comunes/ErrorCarga'
import Marca from '../componentes/comunes/Marca'
import Resumen from '../paginas/panel/Resumen'
import Revisiones from '../paginas/revisiones/Revisiones'
import Tablero from '../paginas/panel/Tablero'
import Usuarios from '../paginas/administracion/Usuarios'
import VistaParcelas from '../paginas/parcelas/VistaParcelas'
import { useCarga } from '../hooks/useCarga'
import { useRuta } from '../hooks/useRuta'
import { LEMA_ROL, rolDeSesion, vistaParaRol } from '../lib/roles'

const TITULOS = {
  resumen: 'Resumen general',
  alertas: 'Alertas y ruta',
  parcelas: 'Parcelas',
  revisiones: 'Revisiones',
  usuarios: 'Usuarios',
  administracion: 'Resumen y accesos',
  brotes: 'Vigilancia de brotes',
  equipo: 'Equipo de agrónomos',
  comunicados: 'Comunicados',
}

export default function App() {
  const { vista, parcelaId, usuarioId, ir } = useRuta()
  const sesion = useCarga(obtenerSesion, [])
  const rol = rolDeSesion(sesion.datos)
  // Cada rol solo ve su apartado; si la dirección pide otra pantalla, se muestra la inicial de su rol
  const vistaVisible = rol ? vistaParaRol(rol, vista) : vista
  // Solo el agrónomo tiene revisiones pendientes; alimenta el contador del menú
  const pendientes = useCarga(
    () => (rol === 'agronomo' ? obtenerRevisiones('pendientes') : Promise.resolve(null)),
    [rol],
    { refrescoMs: 60000 },
  )

  useEffect(() => {
    document.title = `${TITULOS[vistaVisible]} · OjoDChakra`
  }, [vistaVisible])

  // Sin sesión no se ve ningún dato del panel
  if (sesion.error && !sesion.datos) {
    return (
      <main className="acceso">
        <ErrorCarga error={sesion.error} titulo="No se pudo abrir el panel" onReintentar={sesion.recargar} />
      </main>
    )
  }
  if (!sesion.datos) return null
  if (!rol) return <Acceso onIngreso={sesion.recargar} />

  const salir = async () => {
    await cerrarSesion()
    sesion.recargar()
  }

  const esAdministrador = rol === 'administrador'

  return (
    <div className="shell">
      <BarraLateral
        vista={vistaVisible}
        rol={rol}
        pendientes={pendientes.datos ? pendientes.datos.length : null}
        sesion={sesion.datos}
        onSalir={salir}
      />
      <main className="contenido">
        <div className="marca-movil">
          <Marca tamano={36} lema={LEMA_ROL[rol]} />
        </div>
        {vistaVisible === 'resumen' && <Resumen onIr={ir} />}
        {vistaVisible === 'alertas' && <Tablero onVerHistorial={(id) => ir('parcelas', id)} />}
        {vistaVisible === 'parcelas' && (
          <VistaParcelas
            parcelaId={parcelaId}
            onSeleccionar={(id) => ir('parcelas', id)}
            onVolver={() => ir('parcelas')}
          />
        )}
        {vistaVisible === 'revisiones' && <Revisiones />}
        {vistaVisible === 'usuarios' && (
          <Usuarios
            usuarioId={usuarioId}
            onSeleccionar={(id) => ir('usuarios', id)}
            onVolver={() => ir('usuarios')}
            esAdministrador={esAdministrador}
          />
        )}
        {['administracion', 'brotes', 'equipo', 'comunicados'].includes(vistaVisible) && (
          <Administracion seccion={vistaVisible} />
        )}
      </main>
    </div>
  )
}
