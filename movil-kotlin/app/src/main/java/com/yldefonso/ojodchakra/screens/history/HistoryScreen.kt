package com.yldefonso.ojodchakra.screens.history

import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yldefonso.ojodchakra.data.model.Diagnostico
import com.yldefonso.ojodchakra.ui.componentes.EncabezadoPantalla
import com.yldefonso.ojodchakra.ui.componentes.EstadoVacio
import com.yldefonso.ojodchakra.ui.componentes.Insignia
import com.yldefonso.ojodchakra.ui.componentes.Tarjeta
import com.yldefonso.ojodchakra.ui.componentes.TipoEstado
import com.yldefonso.ojodchakra.ui.theme.LocalColoresApp
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import com.yldefonso.ojodchakra.ui.componentes.EtiquetaSeccion
import com.yldefonso.ojodchakra.ui.componentes.colorDeEstado
import com.yldefonso.ojodchakra.ui.componentes.tipoDeSeveridad
import java.util.Calendar
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HistoryScreen(
    onReporteClick: (String) -> Unit,
    onBack: (() -> Unit)?,
    viewModel: HistoryViewModel = viewModel()
) {
    val diagnosticos by viewModel.diagnosticos.collectAsState()
    var mostrarDialogo by remember { mutableStateOf(false) }
    val colores = LocalColoresApp.current

    val subtitulo = if (diagnosticos.isEmpty()) "Sin reportes guardados"
    else "${diagnosticos.size} diagnóstico(s) registrado(s)"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EncabezadoPantalla(
            titulo = "Historial",
            subtitulo = subtitulo,
            onVolver = onBack,
            acciones = {
                if (diagnosticos.isNotEmpty()) {
                    IconButton(
                        onClick = { mostrarDialogo = true },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colores.bandaTexto.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = IconosOjoD.Papelera,
                            contentDescription = "Limpiar historial",
                            tint = colores.bandaTexto
                        )
                    }
                }
            }
        )

        if (diagnosticos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EstadoVacio(
                    icono = IconosOjoD.Historial,
                    titulo = "Aún no hay reportes",
                    descripcion = "Escanea un cultivo para generar tu primer diagnóstico. Quedará guardado aquí."
                )
            }
        } else {
            // Agrupa por día manteniendo el orden de la lista (los más recientes primero)
            val grupos = remember(diagnosticos) { diagnosticos.groupBy { etiquetaDia(it.fechaCaptura) } }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp,
                    vertical = 18.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "resumen") { ResumenHistorial(diagnosticos) }
                grupos.forEach { (dia, lista) ->
                    item(key = "dia-$dia") {
                        EtiquetaSeccion(dia, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(lista, key = { it.id }) { diagnostico ->
                        ReporteItem(
                            diagnostico = diagnostico,
                            onClick = { onReporteClick(diagnostico.id) }
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { mostrarDialogo = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("¿Eliminar todo el historial?") },
            text = {
                Text(
                    text = "Se borrarán permanentemente todos los reportes y sus fotos de este celular.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.borrarHistorial()
                        mostrarDialogo = false
                    }
                ) {
                    Text("Eliminar todo", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogo = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/** Resumen del historial: total, pendientes de enviar y reportes con alguna plaga. */
@Composable
private fun ResumenHistorial(diagnosticos: List<Diagnostico>) {
    val porEnviar = diagnosticos.count { it.estadoSincronizacion == "PENDIENTE" }
    val conPlaga = diagnosticos.count { it.plagaDetectada != PLAGA_SANA }
    val colores = LocalColoresApp.current
    Tarjeta(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            CifraResumen("Reportes", diagnosticos.size, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            DivisorVertical()
            CifraResumen(
                "Por enviar",
                porEnviar,
                if (porEnviar > 0) colores.alertaTexto else MaterialTheme.colorScheme.onSurface,
                Modifier.weight(1f)
            )
            DivisorVertical()
            CifraResumen(
                "Con plaga",
                conPlaga,
                if (conPlaga > 0) colores.peligroTexto else MaterialTheme.colorScheme.onSurface,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CifraResumen(etiqueta: String, valor: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(
        modifier = modifier.padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = valor.toString(), style = MaterialTheme.typography.headlineMedium, color = color)
        Text(
            text = etiqueta.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DivisorVertical() {
    Box(
        modifier = Modifier
            .padding(vertical = 14.dp)
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun ReporteItem(diagnostico: Diagnostico, onClick: () -> Unit) {
    val pendiente = diagnostico.estadoSincronizacion == "PENDIENTE"
    val esSana = diagnostico.plagaDetectada == PLAGA_SANA
    val tipo = when {
        esSana -> TipoEstado.EXITO
        tipoDeSeveridad(diagnostico.nivelSeveridad) == TipoEstado.NEUTRO -> TipoEstado.ALERTA
        else -> tipoDeSeveridad(diagnostico.nivelSeveridad)
    }
    val (_, tinteTipo) = colorDeEstado(tipo)
    val confianza = if (diagnostico.confianza <= 1f) diagnostico.confianza * 100f else diagnostico.confianza

    Tarjeta(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        padding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Foto con una marca del estado de la hoja en la esquina
            Box {
                FotoReporte(
                    ruta = diagnostico.rutaFoto,
                    ladoMaximo = 200,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 5.dp, y = 5.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(tinteTipo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (esSana) IconosOjoD.Salud else IconosOjoD.Ciencia,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = diagnostico.plagaEnEspanol,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 23.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = IconosOjoD.Reloj,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${horaDe(diagnostico.fechaCaptura)} · ${confianza.roundToInt()} % de confianza",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Insignia(
                        texto = if (pendiente) "Por enviar" else "Enviado",
                        tipo = if (pendiente) TipoEstado.ALERTA else TipoEstado.EXITO,
                        icono = if (pendiente) IconosOjoD.Sincronizar else IconosOjoD.NubeOk
                    )
                    if (diagnostico.estadoRevision != "NINGUNA") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Insignia(
                            texto = if (diagnostico.estadoRevision == "SOLICITADA") "En revisión" else "Revisado",
                            tipo = TipoEstado.INFO,
                            icono = IconosOjoD.Agronomo
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconosOjoD.Siguiente,
                    contentDescription = "Ver detalle",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private const val PLAGA_SANA = "Potato___healthy"
private val ZONA_LIMA: TimeZone = TimeZone.getTimeZone("America/Lima")

/** "Hoy", "Ayer" o la fecha completa, por ejemplo "Domingo 30 de noviembre". */
private fun etiquetaDia(milisegundos: Long): String {
    val hoy = Calendar.getInstance(ZONA_LIMA)
    val ayer = Calendar.getInstance(ZONA_LIMA).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val fecha = Calendar.getInstance(ZONA_LIMA).apply { timeInMillis = milisegundos }
    fun mismoDia(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    return when {
        mismoDia(fecha, hoy) -> "Hoy"
        mismoDia(fecha, ayer) -> "Ayer"
        else -> SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "PE"))
            .apply { timeZone = ZONA_LIMA }
            .format(Date(milisegundos))
            .replaceFirstChar { it.uppercase() }
    }
}

private fun horaDe(milisegundos: Long): String =
    SimpleDateFormat("HH:mm", Locale("es", "PE")).apply { timeZone = ZONA_LIMA }.format(Date(milisegundos))

// ---- UTILIDADES COMPARTIDAS CON EL DETALLE ----

@Composable
internal fun FotoReporte(ruta: String, ladoMaximo: Int, modifier: Modifier) {
    val bitmap by produceState<Bitmap?>(initialValue = null, ruta) {
        value = withContext(Dispatchers.IO) { decodificarImagen(ruta, ladoMaximo) }
    }
    val imagen = bitmap
    if (imagen != null) {
        Image(
            bitmap = imagen.asImageBitmap(),
            contentDescription = "Foto del reporte",
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

internal fun decodificarImagen(ruta: String, ladoMaximo: Int): Bitmap? {
    val soloMedidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(ruta, soloMedidas)

    var muestra = 1
    while (soloMedidas.outWidth / muestra > ladoMaximo ||
        soloMedidas.outHeight / muestra > ladoMaximo
    ) {
        muestra *= 2
    }

    val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
    return BitmapFactory.decodeFile(ruta, opciones)
}

// Formateador fijado en la zona horaria de Perú (America/Lima - UTC-5)
internal fun formatearFecha(milisegundos: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE"))
    sdf.timeZone = TimeZone.getTimeZone("America/Lima")
    return sdf.format(Date(milisegundos))
}

internal fun textoEstado(estado: String): String = when (estado) {
    "PENDIENTE" -> "Pendiente de enviar"
    "SINCRONIZADO" -> "Enviado al servidor"
    else -> estado
}
