package com.yldefonso.ojodchakra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import com.yldefonso.ojodchakra.navigation.AppNavigation
import com.yldefonso.ojodchakra.notificaciones.AvisosComunicados
import com.yldefonso.ojodchakra.sesion.SesionUsuario
import com.yldefonso.ojodchakra.sincronizacion.ProgramadorSincronizacion
import com.yldefonso.ojodchakra.ui.theme.OjoDChakraTheme
import com.yldefonso.ojodchakra.util.PreferenciasApp

class MainActivity : ComponentActivity() {

    // Respuesta del permiso de notificaciones. Si el usuario lo niega, los avisos quedan silenciados.
    private val respuestaNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferenciasApp.cargar(this)
        SesionUsuario.cargar(this)
        com.yldefonso.ojodchakra.red.EstadoRed.iniciar(this)
        ProgramadorSincronizacion.programarPeriodica(this)
        AvisosComunicados.crearCanal(this)
        AvisosComunicados.pedirPermisoUnaVez(this) { permiso -> respuestaNotificaciones.launch(permiso) }
        enableEdgeToEdge()
        setContent {
            val oscuro = when (PreferenciasApp.tema) {
                PreferenciasApp.TEMA_OSCURO -> true
                PreferenciasApp.TEMA_CLARO -> false
                else -> isSystemInDarkTheme()
            }
            OjoDChakraTheme(darkTheme = oscuro) {
                AppNavigation()
            }
        }
    }
}
