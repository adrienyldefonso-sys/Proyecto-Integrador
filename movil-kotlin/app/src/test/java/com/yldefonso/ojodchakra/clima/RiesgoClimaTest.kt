package com.yldefonso.ojodchakra.clima

import org.junit.Assert.assertEquals
import org.junit.Test

class RiesgoClimaTest {

    private fun dia(lluvia: Double = 0.0, tempMin: Double = 25.0, humedad: Double = 60.0) =
        DiaClima(lluviaMm = lluvia, tempMin = tempMin, humedadMedia = humedad)

    @Test
    fun sin_pronostico_no_inventa_un_nivel() {
        assertEquals(NivelRiesgoClima.SIN_DATOS, RiesgoClima.evaluar(emptyList()))
    }

    @Test
    fun lluvia_con_temperatura_fresca_es_riesgo_alto() {
        assertEquals(NivelRiesgoClima.ALTO, RiesgoClima.evaluar(listOf(dia(lluvia = 2.0, tempMin = 15.0))))
    }

    @Test
    fun lluvia_con_frio_extremo_no_es_riesgo_alto() {
        assertEquals(NivelRiesgoClima.SIN_RIESGO, RiesgoClima.evaluar(listOf(dia(lluvia = 2.0, tempMin = 5.0))))
    }

    @Test
    fun llovizna_menor_a_un_milimetro_no_cuenta() {
        assertEquals(NivelRiesgoClima.SIN_RIESGO, RiesgoClima.evaluar(listOf(dia(lluvia = 0.5, tempMin = 15.0))))
    }

    @Test
    fun dos_dias_seguidos_con_humedad_alta_es_riesgo_medio() {
        val dias = listOf(dia(humedad = 95.0), dia(humedad = 92.0), dia(humedad = 70.0))
        assertEquals(NivelRiesgoClima.MEDIO, RiesgoClima.evaluar(dias))
    }

    @Test
    fun humedad_alta_interrumpida_no_es_riesgo_medio() {
        val dias = listOf(dia(humedad = 95.0), dia(humedad = 80.0), dia(humedad = 95.0))
        assertEquals(NivelRiesgoClima.SIN_RIESGO, RiesgoClima.evaluar(dias))
    }

    @Test
    fun solo_mira_los_tres_primeros_dias() {
        val dias = listOf(dia(), dia(), dia(), dia(lluvia = 5.0, tempMin = 15.0))
        assertEquals(NivelRiesgoClima.SIN_RIESGO, RiesgoClima.evaluar(dias))
    }
}
