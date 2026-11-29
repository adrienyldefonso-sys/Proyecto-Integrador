package com.yldefonso.ojodchakra.clima

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.yldefonso.ojodchakra.data.model.PronosticoDia
import com.yldefonso.ojodchakra.local.AppDatabase
import com.yldefonso.ojodchakra.ui.componentes.Insignia
import com.yldefonso.ojodchakra.ui.componentes.TipoEstado

fun textoNivel(nivel: NivelRiesgoClima): String = when (nivel) {
    NivelRiesgoClima.ALTO -> "Riesgo alto"
    NivelRiesgoClima.MEDIO -> "Riesgo medio"
    NivelRiesgoClima.SIN_RIESGO -> "Sin riesgo"
    NivelRiesgoClima.SIN_DATOS -> "Sin datos"
}

fun tipoNivel(nivel: NivelRiesgoClima): TipoEstado = when (nivel) {
    NivelRiesgoClima.ALTO -> TipoEstado.PELIGRO
    NivelRiesgoClima.MEDIO -> TipoEstado.ALERTA
    NivelRiesgoClima.SIN_RIESGO -> TipoEstado.EXITO
    NivelRiesgoClima.SIN_DATOS -> TipoEstado.NEUTRO
}

/** Frase para el detalle: describe el clima, no el diagnóstico de la foto. */
fun frase(nivel: NivelRiesgoClima): String = when (nivel) {
    NivelRiesgoClima.ALTO -> "El clima favorece el tizón. Revisa tus plantas."
    NivelRiesgoClima.MEDIO -> "Humedad alta y sostenida. Vigila las hojas."
    NivelRiesgoClima.SIN_RIESGO -> "El clima no favorece el tizón."
    NivelRiesgoClima.SIN_DATOS -> "Sincroniza con internet para ver el clima."
}

internal fun haceCuanto(fechaMillis: Long, ahora: Long = System.currentTimeMillis()): String {
    val minutos = (ahora - fechaMillis) / 60_000
    return when {
        minutos < 60 -> "actualizado hace ${maxOf(minutos, 1)} min"
        minutos < 24 * 60 -> "actualizado hace ${minutos / 60} h"
        else -> "actualizado hace ${minutos / (24 * 60)} d"
    }
}

/** Etiqueta compacta para la lista de parcelas. */
@Composable
fun RiesgoClimaChip(parcelaId: String, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val dao = remember(contexto) { AppDatabase.getInstance(contexto).pronosticoDao() }
    val dias: List<PronosticoDia> by dao.observarDeParcela(parcelaId).collectAsState(initial = emptyList())
    val nivel = RiesgoClima.evaluar(dias.map { DiaClima(it.lluviaMm, it.tempMin, it.humedadMedia) })
    val corto = when (nivel) {
        NivelRiesgoClima.ALTO -> "riesgo alto"
        NivelRiesgoClima.MEDIO -> "riesgo medio"
        NivelRiesgoClima.SIN_RIESGO -> "sin riesgo"
        NivelRiesgoClima.SIN_DATOS -> "sin datos"
    }
    Insignia(texto = "Clima: $corto", tipo = tipoNivel(nivel), modifier = modifier)
}
