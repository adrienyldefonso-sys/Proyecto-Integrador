package com.yldefonso.ojodchakra.sincronizacion

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yldefonso.ojodchakra.clima.actualizarPronosticos
import com.yldefonso.ojodchakra.local.AppDatabase
import com.yldefonso.ojodchakra.notificaciones.AvisosComunicados
import com.yldefonso.ojodchakra.red.ClienteApiHttp
import com.yldefonso.ojodchakra.sesion.SesionUsuario

/**
 * Sincroniza en segundo plano, aunque la app esté cerrada.
 * Si no hay señal o el servidor falla, WorkManager reintenta más tarde.
 */
class SincronizacionWorker(
    contexto: Context,
    parametros: WorkerParameters
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        // El trabajo puede arrancar sin que se abra la app: hay que leer la sesión guardada
        SesionUsuario.cargar(applicationContext)
        // Invitado o sin cuenta: no hay a qué enviar los datos. Se intenta de nuevo cuando inicie sesión.
        if (!SesionUsuario.cuentaActiva) {
            Log.d("SincronizacionWorker", "Sin cuenta activa: no se sincroniza ni se revisan avisos")
            return Result.success()
        }
        return try {
            val dao = AppDatabase.getInstance(applicationContext).sincronizacionDao()
            val cliente = ClienteApiHttp()
            val resumen = Sincronizador(dao, cliente) { SesionUsuario.propietarioActual }.sincronizar()
            if (resumen.sinConexion) {
                Result.retry()
            } else {
                runCatching { actualizarPronosticos(applicationContext, SesionUsuario.propietarioActual) }
                SesionUsuario.usuarioId?.let { usuario ->
                    runCatching { AvisosComunicados.revisar(applicationContext, cliente, usuario) }
                }
                Result.success()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
