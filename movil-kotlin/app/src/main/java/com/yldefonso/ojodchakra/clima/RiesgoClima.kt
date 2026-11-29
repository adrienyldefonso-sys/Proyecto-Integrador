package com.yldefonso.ojodchakra.clima

import kotlin.math.max

enum class NivelRiesgoClima { ALTO, MEDIO, SIN_RIESGO, SIN_DATOS }

data class DiaClima(val lluviaMm: Double, val tempMin: Double, val humedadMedia: Double)

/**
 * Riesgo de tizón tardío según el pronóstico de los próximos días.
 * Borrador: los umbrales deben validarse con el agrónomo antes de usarlos.
 */
object RiesgoClima {
    const val DIAS_ANALIZADOS = 3
    const val LLUVIA_MINIMA_MM = 1.0
    const val TEMP_MIN_FAVORABLE = 10.0
    const val TEMP_MAX_FAVORABLE = 20.0
    const val HUMEDAD_ALTA = 90.0
    const val DIAS_HUMEDOS_SEGUIDOS = 2

    fun evaluar(dias: List<DiaClima>): NivelRiesgoClima {
        val proximos = dias.take(DIAS_ANALIZADOS)
        if (proximos.isEmpty()) return NivelRiesgoClima.SIN_DATOS

        // Regla 1: lluvia y temperatura mínima en el rango favorable
        val hayLluviaFavorable = proximos.any {
            it.lluviaMm >= LLUVIA_MINIMA_MM && it.tempMin in TEMP_MIN_FAVORABLE..TEMP_MAX_FAVORABLE
        }
        if (hayLluviaFavorable) return NivelRiesgoClima.ALTO

        // Regla 2: días seguidos con humedad alta
        var seguidos = 0
        var maximoSeguidos = 0
        for (dia in proximos) {
            seguidos = if (dia.humedadMedia >= HUMEDAD_ALTA) seguidos + 1 else 0
            maximoSeguidos = max(maximoSeguidos, seguidos)
        }
        return if (maximoSeguidos >= DIAS_HUMEDOS_SEGUIDOS) NivelRiesgoClima.MEDIO else NivelRiesgoClima.SIN_RIESGO
    }
}
