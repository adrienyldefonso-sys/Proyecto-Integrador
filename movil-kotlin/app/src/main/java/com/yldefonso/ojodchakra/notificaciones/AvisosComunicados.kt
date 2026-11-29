package com.yldefonso.ojodchakra.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yldefonso.ojodchakra.MainActivity
import com.yldefonso.ojodchakra.red.ClienteApi
import com.yldefonso.ojodchakra.red.ComunicadoRemoto

/**
 * Muestra como notificación los avisos del equipo técnico que el agricultor todavía no ha visto.
 * Solo cuentan los avisos creados después de instalar la app: los anteriores no se notifican.
 */
object AvisosComunicados {

    private const val TAG = "AvisosComunicados"
    private const val CANAL = "comunicados"
    private const val ARCHIVO = "ojodchakra_avisos"
    private const val CLAVE_PERMISO_PEDIDO = "permiso_notificaciones_pedido"
    private const val MAX_RECORDADOS = 200

    /** Crea el canal de notificaciones. Android lo muestra en los ajustes de la app. */
    fun crearCanal(contexto: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(
            CANAL,
            "Avisos de OjoDChakra",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos del equipo técnico sobre tus parcelas."
        }
        contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /** Pide el permiso de notificaciones una sola vez, en Android 13 o superior. */
    fun pedirPermisoUnaVez(contexto: Context, pedir: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        if (preferencias.getBoolean(CLAVE_PERMISO_PEDIDO, false)) return
        preferencias.edit().putBoolean(CLAVE_PERMISO_PEDIDO, true).apply()
        val concedido = ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!concedido) pedir(Manifest.permission.POST_NOTIFICATIONS)
    }

    /** En Android 13 o superior hace falta el permiso, y las notificaciones deben estar activas. */
    fun puedeMostrar(contexto: Context): Boolean {
        val permitido = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                contexto,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        return permitido && NotificationManagerCompat.from(contexto).areNotificationsEnabled()
    }

    /**
     * Llamado al sincronizar: notifica los avisos creados desde que se instaló la app
     * y que este usuario aún no vio. Si no hay permiso, quedan pendientes para más tarde.
     */
    suspend fun revisar(contexto: Context, cliente: ClienteApi, usuarioId: String) {
        val avisos = cliente.obtenerComunicados() ?: run {
            Log.w(TAG, "No se pudieron leer los comunicados: revisa la conexión, la clave o el servidor")
            return
        }
        val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        val clave = "vistos_$usuarioId"
        val vistos = preferencias.getStringSet(clave, emptySet()) ?: emptySet()

        val instalacion = instalacionEnMilisegundos(contexto)
        val nuevos = avisos.filter { it.id !in vistos && it.creado >= instalacion }
        val permiso = puedeMostrar(contexto)
        Log.d(TAG, "Avisos recibidos: ${avisos.size} · nuevos desde la instalación: ${nuevos.size} · puede mostrar: $permiso")
        if (nuevos.isEmpty()) return

        val mostrables = if (permiso) nuevos else emptyList()
        mostrables.forEach { mostrar(contexto, it) }
        guardar(preferencias, clave, vistos + mostrables.map { it.id })
    }

    @SuppressLint("MissingPermission")
    private fun mostrar(contexto: Context, aviso: ComunicadoRemoto) {
        val abrir = Intent(contexto, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendiente = PendingIntent.getActivity(
            contexto,
            aviso.id.hashCode(),
            abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(contexto, CANAL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.mensaje))
            .setContentIntent(pendiente)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(contexto).notify(aviso.id.hashCode(), notificacion)
    }

    /** Momento en que se instaló la app: los avisos anteriores a esa fecha no se notifican. */
    private fun instalacionEnMilisegundos(contexto: Context): Long =
        contexto.packageManager.getPackageInfo(contexto.packageName, 0).firstInstallTime

    private fun guardar(preferencias: SharedPreferences, clave: String, ids: Set<String>) {
        preferencias.edit()
            .putStringSet(clave, ids.toList().takeLast(MAX_RECORDADOS).toSet())
            .apply()
    }
}
