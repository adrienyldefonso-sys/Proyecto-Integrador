package com.yldefonso.ojodchakra.screens.parcelas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.yldefonso.ojodchakra.clima.DiaClima
import com.yldefonso.ojodchakra.clima.NivelRiesgoClima
import com.yldefonso.ojodchakra.clima.RiesgoClima
import com.yldefonso.ojodchakra.clima.frase
import com.yldefonso.ojodchakra.clima.haceCuanto
import com.yldefonso.ojodchakra.clima.textoNivel
import com.yldefonso.ojodchakra.clima.tipoNivel
import com.yldefonso.ojodchakra.data.model.Diagnostico
import com.yldefonso.ojodchakra.data.model.ParcelaConConteo
import com.yldefonso.ojodchakra.data.model.PronosticoDia
import com.yldefonso.ojodchakra.local.AppDatabase
import com.yldefonso.ojodchakra.ui.componentes.EncabezadoPantalla
import com.yldefonso.ojodchakra.ui.componentes.EstadoVacio
import com.yldefonso.ojodchakra.ui.componentes.IconoContenedor
import com.yldefonso.ojodchakra.ui.componentes.Insignia
import com.yldefonso.ojodchakra.ui.componentes.Tarjeta
import com.yldefonso.ojodchakra.ui.componentes.TipoEstado
import com.yldefonso.ojodchakra.ui.componentes.colorDeEstado
import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD
import com.yldefonso.ojodchakra.ui.mapa.MapaBase
import com.yldefonso.ojodchakra.ui.mapa.MarcadorMapa
import com.yldefonso.ojodchakra.util.FormatoParcela
import com.yldefonso.ojodchakra.util.UbicacionHelper
import kotlinx.coroutines.flow.map
import java.util.Locale
import kotlin.math.roundToInt

/** Envoltorio para distinguir "todavía cargando" de "la parcela no existe". */
private class ConteoCargado(val parcela: ParcelaConConteo?)

@Composable
fun ParcelaDetalleScreen(parcelaId: String, onBack: () -> Unit) {
    val contexto = LocalContext.current
    val db = remember(contexto) { AppDatabase.getInstance(contexto) }
    val estado by db.parcelaDao().observarConteoPorId(parcelaId)
        .map { ConteoCargado(it) }
        .collectAsState(initial = null)
    val dias: List<PronosticoDia> by db.pronosticoDao()
        .observarDeParcela(parcelaId)
        .collectAsState(initial = emptyList())
    val ultimo: Diagnostico? by db.diagnosticoDao()
        .observarUltimoDeParcela(parcelaId)
        .collectAsState(initial = null)

    val cargado = estado
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            cargado == null -> {
                EncabezadoPantalla(titulo = "Parcela", onVolver = onBack)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            cargado.parcela == null -> {
                EncabezadoPantalla(titulo = "Parcela", onVolver = onBack)
                EstadoVacio(
                    icono = IconosOjoD.Parcela,
                    titulo = "Esta parcela ya no existe",
                    descripcion = "Vuelve a la lista y elige otra.",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            else -> ContenidoDetalle(
                conteo = cargado.parcela,
                dias = dias,
                ultimo = ultimo,
                onBack = onBack
            )
        }
    }
}

@Composable
private fun ColumnScope.ContenidoDetalle(
    conteo: ParcelaConConteo,
    dias: List<PronosticoDia>,
    ultimo: Diagnostico?,
    onBack: () -> Unit
) {
    val parcela = conteo.parcela
    val nivel = RiesgoClima.evaluar(dias.map { DiaClima(it.lluviaMm, it.tempMin, it.humedadMedia) })
    val subtitulo = listOf(parcela.cultivo, parcela.referencia).filter { it.isNotBlank() }.joinToString(" · ")

    EncabezadoPantalla(
        titulo = parcela.nombre,
        subtitulo = subtitulo.ifBlank { null },
        onVolver = onBack
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        TarjetaRiesgo(nivel = nivel, dias = dias)

        Seccion(titulo = "Próximos 3 días") {
            if (dias.isEmpty()) {
                Text(
                    text = "Aún no hay pronóstico para esta parcela.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    dias.take(RiesgoClima.DIAS_ANALIZADOS).forEach { dia ->
                        DiaTile(dia = dia, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }

        Seccion(titulo = "Último diagnóstico") {
            TarjetaUltimo(ultimo = ultimo)
        }

        Seccion(titulo = "Ubicación y datos") {
            TarjetaParcela(conteo = conteo)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = IconosOjoD.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "El pronóstico previene. El diagnóstico sale de la foto de la hoja.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Título de sección con barra de acento: separa claramente cada bloque. */
@Composable
private fun TituloSeccion(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        TituloSeccion(texto = titulo)
        contenido()
    }
}

@Composable
private fun TarjetaRiesgo(nivel: NivelRiesgoClima, dias: List<PronosticoDia>) {
    val (fondo, tinte) = colorDeEstado(tipoNivel(nivel))
    Tarjeta(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoContenedor(
                icono = IconosOjoD.Salud,
                tamano = 60.dp,
                fondo = fondo,
                tinte = tinte
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Riesgo de tizón",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = textoNivel(nivel),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = frase(nivel),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (dias.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = haceCuanto(dias.first().fechaConsulta),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DiaTile(dia: PronosticoDia, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp)
    ) {
        Text(
            text = fechaCorta(dia.dia),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "${decimal(dia.lluviaMm)} mm",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "lluvia",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "${dia.tempMin.roundToInt()}–${dia.tempMax.roundToInt()} °C",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "temperatura",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "${dia.humedadMedia.roundToInt()} %",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "humedad",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TarjetaUltimo(ultimo: Diagnostico?) {
    if (ultimo == null) {
        Tarjeta(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
            Text(
                text = "Todavía no hay diagnósticos en esta parcela.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val esSana = ultimo.plagaDetectada == "Potato___healthy"
    val confianza = if (ultimo.confianza <= 1f) ultimo.confianza * 100f else ultimo.confianza

    Tarjeta(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoContenedor(
                icono = if (esSana) IconosOjoD.Salud else IconosOjoD.Ciencia,
                tamano = 52.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ultimo.plagaEnEspanol,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${hace(ultimo.fechaCaptura)} · ${confianza.roundToInt()} % de confianza",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (ultimo.estadoRevision != "NINGUNA") {
            Spacer(modifier = Modifier.height(14.dp))
            val (texto, tipo) = when (ultimo.estadoRevision) {
                "SOLICITADA" -> "Revisión pendiente" to TipoEstado.ALERTA
                "CONFIRMADA" -> "Confirmado por el agrónomo" to TipoEstado.EXITO
                "CORREGIDA" -> "Corregido por el agrónomo" to TipoEstado.INFO
                else -> "Sin revisión" to TipoEstado.NEUTRO
            }
            Insignia(texto = texto, tipo = tipo)
        }
    }
}

@Composable
private fun TarjetaParcela(conteo: ParcelaConConteo) {
    val parcela = conteo.parcela
    val latitud = parcela.latitud
    val longitud = parcela.longitud

    Tarjeta(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        MapaParcela(
            latitud = latitud,
            longitud = longitud,
            nombre = parcela.nombre,
            id = parcela.id
        )
        Spacer(modifier = Modifier.height(10.dp))
        FilaSeparador()
        FilaDato(
            icono = IconosOjoD.Gps,
            etiqueta = "Coordenadas",
            valor = if (parcela.tieneCoordenadas && latitud != null && longitud != null) {
                FormatoParcela.coordenadas(latitud, longitud)
            } else {
                "Sin ubicación"
            }
        )
        FilaSeparador()
        FilaDato(
            icono = IconosOjoD.Historial,
            etiqueta = "Diagnósticos",
            valor = conteo.totalDiagnosticos.toString()
        )
    }
}

/** Mapa con el punto de la parcela. Google Maps necesita internet; sin conexión muestra un aviso. */
@Composable
private fun MapaParcela(latitud: Double?, longitud: Double?, nombre: String, id: String) {
    val contexto = LocalContext.current
    val conInternet = UbicacionHelper.hayInternet(contexto)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        if (latitud != null && longitud != null && conInternet) {
            val punto = LatLng(latitud, longitud)
            MapaBase(
                centro = punto,
                zoom = 16f,
                marcadores = listOf(MarcadorMapa(id = id, posicion = punto, titulo = nombre)),
                modifier = Modifier.fillMaxSize(),
                enfocar = punto
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = IconosOjoD.Gps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        latitud == null || longitud == null -> "Sin ubicación registrada"
                        else -> "El mapa necesita internet"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Fila con icono, etiqueta a la izquierda y valor alineado a la derecha: ocupa todo el ancho. */
@Composable
private fun FilaDato(icono: ImageVector, etiqueta: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoContenedor(icono = icono, tamano = 40.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun FilaSeparador() {
    Spacer(modifier = Modifier.height(10.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
    Spacer(modifier = Modifier.height(10.dp))
}

// "2026-11-28" -> "28/11"
private fun fechaCorta(iso: String): String {
    val partes = iso.split("-")
    return if (partes.size == 3) "${partes[2]}/${partes[1]}" else iso
}

private fun decimal(valor: Double): String = String.format(Locale.US, "%.1f", valor)

private fun hace(fechaMillis: Long): String {
    val minutos = (System.currentTimeMillis() - fechaMillis) / 60_000
    return when {
        minutos < 60 -> "hace ${maxOf(minutos, 1)} min"
        minutos < 24 * 60 -> "hace ${minutos / 60} h"
        else -> "hace ${minutos / (24 * 60)} d"
    }
}
