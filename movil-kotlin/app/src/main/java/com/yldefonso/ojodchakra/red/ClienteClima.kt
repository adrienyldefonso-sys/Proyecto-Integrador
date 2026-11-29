package com.yldefonso.ojodchakra.red

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class PronosticoRemoto(
    val dia: String,
    val lluviaMm: Double,
    val tempMin: Double,
    val tempMax: Double,
    val humedadMedia: Double
)

/** Pide el pronóstico de tres días a Open-Meteo. Devuelve null si no hay respuesta válida. */
class ClienteClima(private val baseUrl: String = "https://api.open-meteo.com/v1/forecast") {

    fun pronostico(latitud: Double, longitud: Double): List<PronosticoRemoto>? {
        val url = URL(
            "$baseUrl?latitude=$latitud&longitude=$longitud" +
                "&daily=precipitation_sum,temperature_2m_min,temperature_2m_max,relative_humidity_2m_mean" +
                "&forecast_days=3&timezone=auto"
        )
        val conexion = url.openConnection() as HttpURLConnection
        return try {
            conexion.connectTimeout = 8000
            conexion.readTimeout = 8000
            conexion.requestMethod = "GET"
            if (conexion.responseCode != 200) return null
            val cuerpo = conexion.inputStream.bufferedReader().use { it.readText() }
            analizar(cuerpo)
        } catch (e: Exception) {
            null
        } finally {
            conexion.disconnect()
        }
    }

    internal fun analizar(cuerpo: String): List<PronosticoRemoto>? {
        val diario = JSONObject(cuerpo).optJSONObject("daily") ?: return null
        val fechas = diario.optJSONArray("time") ?: return null
        val lluvia = diario.optJSONArray("precipitation_sum") ?: return null
        val minima = diario.optJSONArray("temperature_2m_min") ?: return null
        val maxima = diario.optJSONArray("temperature_2m_max") ?: return null
        val humedad = diario.optJSONArray("relative_humidity_2m_mean") ?: return null

        return (0 until fechas.length()).map { i ->
            PronosticoRemoto(
                dia = fechas.getString(i),
                lluviaMm = lluvia.optDouble(i, 0.0),
                tempMin = minima.optDouble(i, 0.0),
                tempMax = maxima.optDouble(i, 0.0),
                humedadMedia = humedad.optDouble(i, 0.0)
            )
        }
    }
}
