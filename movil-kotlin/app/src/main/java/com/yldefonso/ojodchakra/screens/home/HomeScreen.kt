package com.yldefonso.ojodchakra.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yldefonso.ojodchakra.R
import com.yldefonso.ojodchakra.screens.sincronizacion.SincronizacionViewModel
import com.yldefonso.ojodchakra.screens.sincronizacion.TarjetaSincronizacion
import com.yldefonso.ojodchakra.sesion.SesionUsuario
import com.yldefonso.ojodchakra.ui.componentes.AvatarIniciales
import com.yldefonso.ojodchakra.ui.componentes.EtiquetaSeccion
import com.yldefonso.ojodchakra.ui.componentes.FondoCurvasNivel
import com.yldefonso.ojodchakra.ui.componentes.FormaTarjeta
import com.yldefonso.ojodchakra.ui.componentes.Insignia
import com.yldefonso.ojodchakra.ui.componentes.Tarjeta
import com.yldefonso.ojodchakra.ui.componentes.TipoEstado
import com.yldefonso.ojodchakra.ui.componentes.inicialesDe
import com.yldefonso.ojodchakra.ui.componentes.sombraSuave
import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD
import com.yldefonso.ojodchakra.ui.theme.LocalColoresApp
import java.util.Calendar

private fun saludoSegunLaHora(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
}

private val consejosFoto = listOf(
    "Acércate para que la hoja llene casi todo el cuadro.",
    "Usa luz natural o pareja, sin sombras fuertes.",
    "Muestra una sola hoja, sin otros objetos alrededor."
)

// Verdes fijos del bloque de escaneo: se ven igual en modo claro y oscuro
private val VerdeHojaClaro = Color(0xFF3B8A50)
private val VerdeHojaOscuro = Color(0xFF123D1E)
private val Dorado = Color(0xFFE8C26A)

@Composable
fun HomeScreen(
    onStartScan: () -> Unit,
    onVerHistorial: () -> Unit,
    onVerParcelas: () -> Unit,
    onAjustes: () -> Unit = {},
    homeViewModel: HomeViewModel = viewModel(),
    sincronizacionViewModel: SincronizacionViewModel = viewModel()
) {
    val totalParcelas by homeViewModel.totalParcelas.collectAsState()
    val totalReportes by homeViewModel.totalReportes.collectAsState()
    val pendientes by sincronizacionViewModel.pendientes.collectAsState()
    val estadoSincronizacion by sincronizacionViewModel.estado.collectAsState()
    val saludo = remember { saludoSegunLaHora() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        CabeceraInicio(saludo = saludo, onPerfil = onAjustes)

        // El bloque de escaneo se monta sobre el borde de la cabecera
        Column(
            modifier = Modifier
                .offset(y = (-44).dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            TarjetaEscanear(onClick = onStartScan)

            Column {
                EtiquetaSeccion("Tu campo")
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TileParcelas(
                        valor = totalParcelas,
                        onClick = onVerParcelas,
                        modifier = Modifier.weight(1f)
                    )
                    TileReportes(
                        valor = totalReportes,
                        onClick = onVerHistorial,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column {
                EtiquetaSeccion("Estado del equipo")
                Spacer(modifier = Modifier.height(14.dp))
                PulsoEquipo(totalReportes = totalReportes, pendientes = pendientes)
            }

            Column {
                EtiquetaSeccion("Conexión")
                Spacer(modifier = Modifier.height(14.dp))
                TarjetaSincronizacion(
                    pendientes = pendientes,
                    estado = estadoSincronizacion,
                    onSincronizar = sincronizacionViewModel::sincronizar
                )
            }

            Column {
                EtiquetaSeccion("Para una foto confiable")
                Spacer(modifier = Modifier.height(14.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    // Deja ver la sombra de las tarjetas, que si no se cortaría arriba y abajo
                    contentPadding = PaddingValues(top = 4.dp, bottom = 14.dp, end = 4.dp)
                ) {
                    itemsIndexed(consejosFoto) { indice, texto ->
                        ConsejoTarjeta(numero = "%02d".format(indice + 1), texto = texto)
                    }
                }
            }

            Text(
                text = "OjoDChakra v1.0 · Proyecto Integrador · TECSUP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Cabecera: saludo, nombre en serif y acceso al perfil. Deja espacio abajo para el bloque de escaneo. */
@Composable
private fun CabeceraInicio(saludo: String, onPerfil: () -> Unit) {
    val colores = LocalColoresApp.current
    val forma = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(
                Brush.verticalGradient(
                    listOf(colores.bandaFondo, colores.bandaFondo.copy(red = colores.bandaFondo.red * 0.7f, green = colores.bandaFondo.green * 0.75f, blue = colores.bandaFondo.blue * 0.72f))
                )
            )
    ) {
        FondoCurvasNivel(
            modifier = Modifier.matchParentSize(),
            color = colores.bandaTexto.copy(alpha = 0.07f)
        )
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 22.dp, end = 18.dp, top = 14.dp, bottom = 66.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.logo_ojodchakra),
                    contentDescription = "Logotipo de OjoDChakra",
                    // Logo con anillo dorado, del mismo alto que el acceso al perfil
                    modifier = Modifier
                        .size(54.dp)
                        .border(2.dp, Dorado, CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(4.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "OJODCHAKRA",
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.bandaTexto.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
                // Acceso al perfil: avatar con iniciales o ícono si no hay cuenta
                Surface(
                    onClick = onPerfil,
                    shape = CircleShape,
                    color = colores.bandaTexto.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(50.dp)
                        .border(1.dp, colores.bandaTexto.copy(alpha = 0.3f), CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (SesionUsuario.cuentaActiva) {
                            AvatarIniciales(
                                texto = inicialesDe(SesionUsuario.nombre ?: SesionUsuario.usuario),
                                tamano = 42.dp
                            )
                        } else {
                            Icon(
                                imageVector = IconosOjoD.Perfil,
                                contentDescription = "Perfil",
                                tint = colores.bandaTexto
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = saludo.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colores.bandaAcento
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (SesionUsuario.cuentaActiva) SesionUsuario.nombre.orEmpty().ifBlank { "Agricultor" } else "Agricultor",
                style = MaterialTheme.typography.headlineLarge,
                color = colores.bandaTexto
            )
            Text(
                text = "¿Cómo están tus papas hoy?",
                style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                color = colores.bandaTexto.copy(alpha = 0.78f)
            )
        }
    }
}

/** Bloque principal: invita a escanear, con una hoja dibujada dentro de un marco de enfoque. */
@Composable
private fun TarjetaEscanear(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = FormaTarjeta,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .sombraSuave(FormaTarjeta, elevacion = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DIAGNÓSTICO SIN INTERNET",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Escanea una hoja",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Toma una foto y sabrás en segundos si la planta está sana o tiene tizón.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(VerdeHojaClaro, VerdeHojaOscuro)))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = IconosOjoD.Escanear,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Empezar",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            HojaEnfocada(modifier = Modifier.size(width = 104.dp, height = 124.dp))
        }
    }
}

/** Hoja de papa con las esquinas de enfoque de la cámara, dibujada sin imágenes. */
@Composable
private fun HojaEnfocada(modifier: Modifier = Modifier) {
    val fondo = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier = modifier.clip(RoundedCornerShape(22.dp)).background(fondo)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val hoja = Path().apply {
            moveTo(cx, h * 0.16f)
            cubicTo(w * 0.86f, h * 0.30f, w * 0.84f, h * 0.70f, cx, h * 0.86f)
            cubicTo(w * 0.16f, h * 0.70f, w * 0.14f, h * 0.30f, cx, h * 0.16f)
            close()
        }
        drawPath(hoja, brush = Brush.verticalGradient(listOf(VerdeHojaClaro, VerdeHojaOscuro)))
        val nervio = Color.White.copy(alpha = 0.55f)
        val grosor = 1.6.dp.toPx()
        drawLine(nervio, Offset(cx, h * 0.2f), Offset(cx, h * 0.84f), grosor, StrokeCap.Round)
        for (i in 0..2) {
            val y = h * (0.36f + i * 0.14f)
            drawLine(nervio, Offset(cx, y + h * 0.05f), Offset(cx + w * 0.2f, y - h * 0.02f), grosor, StrokeCap.Round)
            drawLine(nervio, Offset(cx, y + h * 0.05f), Offset(cx - w * 0.2f, y - h * 0.02f), grosor, StrokeCap.Round)
        }
        // Esquinas de enfoque en dorado
        val m = 10.dp.toPx()
        val l = 16.dp.toPx()
        val trazo = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        val esquinas = listOf(
            Triple(Offset(m, m), 1f, 1f),
            Triple(Offset(w - m, m), -1f, 1f),
            Triple(Offset(m, h - m), 1f, -1f),
            Triple(Offset(w - m, h - m), -1f, -1f)
        )
        esquinas.forEach { (punto, dx, dy) ->
            val esquina = Path().apply {
                moveTo(punto.x, punto.y + dy * l)
                lineTo(punto.x, punto.y)
                lineTo(punto.x + dx * l, punto.y)
            }
            drawPath(esquina, Dorado, style = trazo)
        }
    }
}

/** Qué parte de los reportes ya se envió y qué parte falta. */
@Composable
private fun PulsoEquipo(totalReportes: Int?, pendientes: Int) {
    val colores = LocalColoresApp.current
    val total = totalReportes ?: 0
    val pendientesAcotados = pendientes.coerceIn(0, maxOf(total, pendientes))
    val enviados = (total - pendientesAcotados).coerceAtLeast(0)
    val fraccionEnviada = if (total == 0) 1f else enviados.toFloat() / total
    val porcentaje = (fraccionEnviada * 100).toInt()

    Tarjeta(padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$porcentaje",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "% enviado",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 7.dp)
                    )
                }
                Text(
                    text = "El análisis funciona aunque no haya señal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Insignia(
                texto = "Activo",
                tipo = TipoEstado.EXITO,
                icono = IconosOjoD.Verificado
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(colores.alertaFondo)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraccionEnviada.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(VerdeHojaClaro, MaterialTheme.colorScheme.primary)))
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "$enviados enviados",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (pendientes == 0) "Todo al día" else "$pendientes por enviar",
                style = MaterialTheme.typography.labelMedium,
                color = if (pendientes == 0) MaterialTheme.colorScheme.onSurfaceVariant else colores.alertaTexto
            )
        }
    }
}

/** Parcelas: bloque verde con degradado y sombra, para dar contraste. */
@Composable
private fun TileParcelas(valor: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.sombraSuave(FormaTarjeta),
        shape = FormaTarjeta,
        color = Color.Transparent,
        contentColor = Color.White
    ) {
        Box(
            modifier = Modifier.background(Brush.linearGradient(listOf(VerdeHojaClaro, VerdeHojaOscuro)))
        ) {
            FondoCurvasNivel(modifier = Modifier.matchParentSize(), color = Color.White.copy(alpha = 0.08f))
            ContenidoTile(
                etiqueta = if (valor == 1) "Parcela" else "Parcelas",
                valor = valor,
                detalle = "Áreas de cultivo",
                icono = IconosOjoD.Parcela,
                colorTexto = Color.White,
                colorSuave = Color.White.copy(alpha = 0.78f),
                colorIcono = Dorado
            )
        }
    }
}

/** Reportes: bloque claro con borde fino y sombra suave. */
@Composable
private fun TileReportes(valor: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Tarjeta(onClick = onClick, modifier = modifier, padding = 0.dp) {
        ContenidoTile(
            etiqueta = if (valor == 1) "Reporte" else "Reportes",
            valor = valor,
            detalle = "Diagnósticos guardados",
            icono = IconosOjoD.Historial,
            colorTexto = MaterialTheme.colorScheme.onSurface,
            colorSuave = MaterialTheme.colorScheme.onSurfaceVariant,
            colorIcono = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ContenidoTile(
    etiqueta: String,
    valor: Int?,
    detalle: String,
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    colorTexto: Color,
    colorSuave: Color,
    colorIcono: Color
) {
    Column(modifier = Modifier.padding(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = etiqueta.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colorSuave
            )
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colorIcono,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = valor?.toString() ?: "–",
            style = MaterialTheme.typography.displayMedium,
            color = colorTexto
        )
        Text(
            text = detalle,
            style = MaterialTheme.typography.bodySmall,
            color = colorSuave
        )
    }
}

@Composable
private fun ConsejoTarjeta(numero: String, texto: String) {
    Tarjeta(modifier = Modifier.width(214.dp), padding = 18.dp) {
        Text(
            text = numero,
            style = MaterialTheme.typography.headlineMedium.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
