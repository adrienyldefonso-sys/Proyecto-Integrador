package com.yldefonso.ojodchakra.red

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Aviso del equipo técnico que la app muestra como notificación, una sola vez. */
data class ComunicadoRemoto(
    val id: String,
    val titulo: String,
    val mensaje: String,
    /** Momento de creación, en milisegundos desde 1970 (UTC). */
    val creado: Long
)

/**
 * Convierte la fecha que envía la API ("2026-11-29T14:20:00.123Z") a milisegundos.
 * Se evita java.time porque la app llega a Android 7 (API 24), donde no existe sin desugaring.
 * Si la fecha no se entiende, el aviso se trata como nuevo: mejor notificarlo una vez que callarlo.
 */
internal fun instanteEnMilisegundos(texto: String): Long {
    val sinFraccion = texto.substringBefore('.').substringBefore('Z')
    val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }
    return runCatching { formato.parse(sinFraccion)?.time }.getOrNull() ?: Long.MAX_VALUE
}
