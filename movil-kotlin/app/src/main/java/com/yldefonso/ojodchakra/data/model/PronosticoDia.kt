package com.yldefonso.ojodchakra.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity

/** Pronóstico de un día para una parcela. Se guarda al sincronizar para usarlo sin señal. */
@Entity(tableName = "pronosticos", primaryKeys = ["parcela_id", "dia"])
data class PronosticoDia(
    @ColumnInfo(name = "parcela_id") val parcelaId: String,
    // Fecha en formato yyyy-MM-dd
    val dia: String,
    @ColumnInfo(name = "lluvia_mm") val lluviaMm: Double,
    @ColumnInfo(name = "temp_min") val tempMin: Double,
    @ColumnInfo(name = "temp_max") val tempMax: Double,
    @ColumnInfo(name = "humedad_media") val humedadMedia: Double,
    @ColumnInfo(name = "fecha_consulta") val fechaConsulta: Long
)
