package com.yldefonso.ojodchakra.screens.history

import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import com.yldefonso.ojodchakra.ui.componentes.BotonPrincipal
import com.yldefonso.ojodchakra.ui.componentes.FormaTarjeta
import com.yldefonso.ojodchakra.ui.componentes.sombraSuave
import com.yldefonso.ojodchakra.ui.theme.Lora
import com.yldefonso.ojodchakra.ui.theme.LocalColoresApp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.material.icons.filled.Share
import kotlinx.coroutines.launch
import com.yldefonso.ojodchakra.reporte.ReportePdf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yldefonso.ojodchakra.ml.Clases
import com.yldefonso.ojodchakra.ml.MotorRecomendaciones
import com.yldefonso.ojodchakra.ui.componentes.BarraProgreso
import com.yldefonso.ojodchakra.ui.componentes.BotonSecundario
import com.yldefonso.ojodchakra.ui.componentes.DatoEtiquetado
import com.yldefonso.ojodchakra.ui.componentes.EncabezadoPantalla
import com.yldefonso.ojodchakra.ui.componentes.EstadoVacio
import com.yldefonso.ojodchakra.ui.componentes.EtiquetaSeccion
import com.yldefonso.ojodchakra.ui.componentes.IconoContenedor
import com.yldefonso.ojodchakra.ui.componentes.Insignia
import com.yldefonso.ojodchakra.ui.componentes.SeparadorSuave
import com.yldefonso.ojodchakra.ui.componentes.Tarjeta
import com.yldefonso.ojodchakra.ui.componentes.TipoEstado
import com.yldefonso.ojodchakra.ui.componentes.colorDeEstado
import com.yldefonso.ojodchakra.ui.componentes.textoDeSeveridad
import com.yldefonso.ojodchakra.ui.componentes.tipoDeSeveridad

@Composable
fun DetailScreen(
    id: String,
    onBack: () -> Unit,
    viewModel: HistoryViewModel = viewModel()
) {
    val diagnostico by remember(id) { viewModel.observarDiagnostico(id) }
        .collectAsState(initial = null)
    val d = diagnostico
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EncabezadoPantalla(
            titulo = "Detalle del reporte",
            subtitulo = d?.let { formatearFecha(it.fechaCaptura) },
            onVolver = onBack
        )

        if (d == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EstadoVacio(
                    icono = IconosOjoD.Ciencia,
                    titulo = "No se encontró el reporte",
                    descripcion = "Es posible que se haya borrado del historial."
                )
            }
            return@Column
        }

        val esSana = d.plagaEnEspanol.contains("sana", ignoreCase = true)
        val porcentaje = if (d.confianza <= 1.0f) d.confianza * 100f else d.confianza
        val pendiente = d.estadoSincronizacion == "PENDIENTE"
        // Si el agrónomo corrigió la plaga, la severidad y el tratamiento son los de esa plaga
        val validada = d.etiquetaValidada?.takeIf { d.estadoRevision == "CORREGIDA" && it.isNotBlank() }
        val recomendacionValidada = validada?.let { MotorRecomendaciones.obtener(it) }
        val nivel = recomendacionValidada?.nivelSeveridad ?: d.nivelSeveridad
        val tratamiento = recomendacionValidada?.tratamiento ?: d.recomendacion

        val colores = LocalColoresApp.current
        val tipoSeveridad = tipoDeSeveridad(nivel)
        val (fondoSeveridad, tinteSeveridad) = colorDeEstado(tipoSeveridad)
        val colorConfianza = if (esSana) MaterialTheme.colorScheme.primary else colores.alertaTexto

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Portada: la foto con el diagnóstico encima, sobre un velo oscuro para que se lea
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .sombraSuave(FormaTarjeta, elevacion = 16.dp)
                    .clip(FormaTarjeta)
            ) {
                FotoReporte(
                    ruta = d.rutaFoto,
                    ladoMaximo = 1024,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.4f to Color.Transparent,
                                1f to Color(0xE6081710)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Insignia(
                        texto = if (esSana) "Cultivo saludable" else "Anomalía detectada",
                        tipo = if (esSana) TipoEstado.EXITO else TipoEstado.ALERTA,
                        icono = if (esSana) IconosOjoD.Salud else IconosOjoD.Ciencia
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = d.plagaEnEspanol,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = IconosOjoD.Reloj,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Capturado el ${formatearFecha(d.fechaCaptura)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Diagnóstico: confianza, severidad y envío en una sola tarjeta
            EtiquetaSeccion("Diagnóstico")
            Tarjeta(padding = 18.dp) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NIVEL DE CONFIANZA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format("%.1f", porcentaje),
                                style = MaterialTheme.typography.displaySmall,
                                color = colorConfianza
                            )
                            Text(
                                text = "%",
                                style = MaterialTheme.typography.titleLarge,
                                color = colorConfianza,
                                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                            )
                        }
                    }
                    Insignia(
                        texto = textoEstado(d.estadoSincronizacion),
                        tipo = if (pendiente) TipoEstado.ALERTA else TipoEstado.EXITO,
                        icono = if (pendiente) IconosOjoD.Sincronizar else IconosOjoD.NubeOk,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                BarraProgreso(
                    valor = porcentaje / 100f,
                    color = if (esSana) MaterialTheme.colorScheme.primary
                    else colorDeEstado(TipoEstado.ALERTA).second
                )

                Spacer(modifier = Modifier.height(16.dp))
                SeparadorSuave()
                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoContenedor(
                        icono = IconosOjoD.Salud,
                        tamano = 46.dp,
                        fondo = fondoSeveridad,
                        tinte = tinteSeveridad
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    DatoEtiquetado(
                        etiqueta = "Nivel de severidad",
                        valor = nivel?.let { textoDeSeveridad(it) } ?: "Sin evaluar",
                        modifier = Modifier.weight(1f)
                    )
                    Insignia(
                        texto = nivel?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Sin evaluar",
                        tipo = tipoSeveridad
                    )
                }
            }

            // Revisión del agrónomo (llega con la sincronización)
            if (d.estadoRevision != "NINGUNA") {
                EtiquetaSeccion("Revisión del agrónomo")
                Tarjeta(padding = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoContenedor(
                            icono = IconosOjoD.Agronomo,
                            tamano = 46.dp,
                            fondo = colores.infoFondo,
                            tinte = colores.infoTexto
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OPINIÓN DEL ESPECIALISTA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Insignia(
                                texto = textoRevision(d.estadoRevision),
                                tipo = when (d.estadoRevision) {
                                    "SOLICITADA" -> TipoEstado.INFO
                                    "CORREGIDA" -> TipoEstado.ALERTA
                                    else -> TipoEstado.EXITO
                                }
                            )
                        }
                    }
                    d.etiquetaValidada
                        ?.takeIf { it.isNotBlank() && d.estadoRevision == "CORREGIDA" }
                        ?.let {
                            Spacer(modifier = Modifier.height(14.dp))
                            DatoEtiquetado(etiqueta = "Plaga validada", valor = Clases.nombre(it))
                        }
                    d.observacionAgronomo
                        ?.takeIf { it.isNotBlank() }
                        ?.let {
                            Spacer(modifier = Modifier.height(14.dp))
                            // Cita del agrónomo con una barra de acento a la izquierda
                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(colores.infoTexto)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "“$it”",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = Lora,
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                }
            }

            // Recomendación
            EtiquetaSeccion("Recomendación de tratamiento")
            Tarjeta(padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoContenedor(icono = IconosOjoD.Tratamiento, tamano = 46.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "QUÉ HACER AHORA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Tratamiento sugerido",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (validada != null) {
                    Insignia(
                        texto = "Según la plaga validada: ${Clases.nombre(validada)}",
                        tipo = TipoEstado.INFO,
                        icono = IconosOjoD.Agronomo
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = tratamiento ?: "Aún no disponible",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Acciones: volver y compartir, lado a lado sobre un panel con borde superior
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotonSecundario(
                    texto = "Volver",
                    onClick = onBack,
                    icono = IconosOjoD.Volver,
                    modifier = Modifier.weight(0.85f)
                )
                BotonPrincipal(
                    texto = "Compartir PDF",
                    onClick = {
                        scope.launch {
                            try {
                                val archivo = viewModel.generarPdf(d)
                                ReportePdf.compartir(context, archivo)
                            } catch (e: Exception) {
                                Toast.makeText(context, "No se pudo crear el PDF", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    icono = IconosOjoD.Compartir,
                    modifier = Modifier.weight(1.15f)
                )
            }
        }
    }
}

private fun textoRevision(estado: String): String = when (estado) {
    "SOLICITADA" -> "Revisión solicitada"
    "CONFIRMADA" -> "Confirmado por agrónomo"
    "CORREGIDA" -> "Corregido por agrónomo"
    else -> "Sin revisión"
}
