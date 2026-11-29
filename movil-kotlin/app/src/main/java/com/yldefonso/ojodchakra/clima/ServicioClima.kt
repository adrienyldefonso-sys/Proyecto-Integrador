package com.yldefonso.ojodchakra.clima

import android.content.Context
import com.yldefonso.ojodchakra.data.model.Parcela
import com.yldefonso.ojodchakra.data.model.PronosticoDia
import com.yldefonso.ojodchakra.local.AppDatabase
import com.yldefonso.ojodchakra.local.PronosticoDao
import com.yldefonso.ojodchakra.red.ClienteClima
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ServicioClima(
    private val pronosticos: PronosticoDao,
    private val cliente: ClienteClima = ClienteClima()
) {
    /** Devuelve cuántas parcelas se actualizaron. Si una falla, las demás siguen. */
    suspend fun actualizar(parcelas: List<Parcela>): Int = withContext(Dispatchers.IO) {
        var actualizadas = 0
        for (parcela in parcelas) {
            val latitud = parcela.latitud ?: continue
            val longitud = parcela.longitud ?: continue
            val remotos = cliente.pronostico(latitud, longitud) ?: continue
            val ahora = System.currentTimeMillis()
            pronosticos.borrarDeParcela(parcela.id)
            pronosticos.guardar(
                remotos.map {
                    PronosticoDia(
                        parcelaId = parcela.id,
                        dia = it.dia,
                        lluviaMm = it.lluviaMm,
                        tempMin = it.tempMin,
                        tempMax = it.tempMax,
                        humedadMedia = it.humedadMedia,
                        fechaConsulta = ahora
                    )
                }
            )
            actualizadas++
        }
        actualizadas
    }
}

/** Actualiza el clima de las parcelas del dueño indicado. Lo usan la sincronización manual y la automática. */
suspend fun actualizarPronosticos(context: Context, propietario: String?): Int {
    val db = AppDatabase.getInstance(context)
    val parcelas = db.parcelaDao().todas().filter { propietario == null || it.usuarioId == propietario }
    return ServicioClima(db.pronosticoDao()).actualizar(parcelas)
}
