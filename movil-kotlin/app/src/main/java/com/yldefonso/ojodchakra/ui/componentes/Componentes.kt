package com.yldefonso.ojodchakra.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD
import com.yldefonso.ojodchakra.ui.theme.LocalColoresApp
import kotlin.math.PI
import kotlin.math.sin

/** Tipos de estado con color semántico (éxito, alerta, peligro, información o neutro). */
enum class TipoEstado { EXITO, ALERTA, PELIGRO, INFO, NEUTRO }

/** Dorado de cosecha: acento de títulos y detalles, igual en ambos temas. */
val DoradoMarca = Color(0xFFE8C26A)

/** Formas de la app: tarjetas amplias, controles medianos y detalles pequeños. */
val FormaTarjeta = RoundedCornerShape(26.dp)
val FormaControl = RoundedCornerShape(18.dp)
val FormaIcono = RoundedCornerShape(14.dp)

/** Dice si el tema activo es oscuro, según la luminosidad del fondo. */
@Composable
fun temaOscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Sombra suave teñida de verde, como la luz que pasa entre hojas.
 * En modo oscuro casi no se ve, por eso las tarjetas llevan además un borde fino.
 */
@Composable
fun Modifier.sombraSuave(forma: Shape = FormaTarjeta, elevacion: Dp = 14.dp): Modifier {
    val tono = if (temaOscuro()) Color.Black else MaterialTheme.colorScheme.primary
    return this.shadow(
        elevation = elevacion,
        shape = forma,
        clip = false,
        ambientColor = tono.copy(alpha = 0.18f),
        spotColor = tono.copy(alpha = 0.28f)
    )
}

/** Líneas de nivel de terreno: el motivo visual de la app. Se dibuja sin imágenes. */
@Composable
fun FondoCurvasNivel(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier = modifier) {
        val lineas = 9
        val grosor = 1.dp.toPx()
        for (i in 0 until lineas) {
            val base = size.height * (i + 1) / (lineas + 1f)
            val amplitud = size.height * (0.04f + 0.02f * (i % 3))
            val frecuencia = 1.0f + i * 0.06f
            val trazo = Path()
            val pasos = 48
            for (k in 0..pasos) {
                val fraccion = k / pasos.toFloat()
                val x = size.width * fraccion
                val y = base + amplitud * sin(fraccion * 2f * PI.toFloat() * frecuencia + i * 0.7f)
                if (k == 0) trazo.moveTo(x, y) else trazo.lineTo(x, y)
            }
            drawPath(path = trazo, color = color, style = Stroke(width = grosor))
        }
    }
}

/**
 * Banda superior de las pantallas: botón de volver, título en serif alineado a la izquierda
 * con un trazo dorado debajo, y acciones a la derecha. Lleva las curvas de nivel de fondo.
 */
@Composable
fun EncabezadoPantalla(
    titulo: String,
    subtitulo: String? = null,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable () -> Unit = {}
) {
    val colores = LocalColoresApp.current
    val forma = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .sombraSuave(forma, elevacion = 10.dp)
            .clip(forma)
            .background(
                Brush.verticalGradient(
                    listOf(colores.bandaFondo, colores.bandaFondo.copy(red = colores.bandaFondo.red * 0.78f, green = colores.bandaFondo.green * 0.82f, blue = colores.bandaFondo.blue * 0.8f))
                )
            )
    ) {
        FondoCurvasNivel(
            modifier = Modifier.matchParentSize(),
            color = colores.bandaTexto.copy(alpha = 0.07f)
        )
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onVolver != null) {
                IconButton(
                    onClick = onVolver,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.dp, colores.bandaTexto.copy(alpha = 0.28f), CircleShape)
                        .background(colores.bandaTexto.copy(alpha = 0.08f))
                ) {
                    Icon(
                        imageVector = IconosOjoD.Volver,
                        contentDescription = "Volver",
                        tint = colores.bandaTexto
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            } else {
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colores.bandaTexto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(DoradoMarca)
                )
                if (subtitulo != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.bandaTexto.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                acciones()
            }
        }
    }
}

/** Etiqueta de sección: texto en mayúsculas espaciadas y una línea fina que llega al borde. */
@Composable
fun EtiquetaSeccion(texto: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = texto.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}

/** Tarjeta con sombra suave y borde fino. Si recibe [onClick], es tocable. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    contenido: @Composable () -> Unit
) {
    val borde = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    val columna: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(padding)) { contenido() }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.sombraSuave(FormaTarjeta),
            shape = FormaTarjeta,
            color = MaterialTheme.colorScheme.surface,
            border = borde,
            content = columna
        )
    } else {
        Surface(
            modifier = modifier.sombraSuave(FormaTarjeta),
            shape = FormaTarjeta,
            color = MaterialTheme.colorScheme.surface,
            border = borde,
            content = columna
        )
    }
}

/** Ícono dentro de un cuadro redondeado. Es el contenedor visual estándar de la app. */
@Composable
fun IconoContenedor(
    icono: ImageVector,
    modifier: Modifier = Modifier,
    tamano: Dp = 44.dp,
    fondo: Color = MaterialTheme.colorScheme.primaryContainer,
    tinte: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(FormaIcono)
            .background(fondo)
            .border(1.dp, tinte.copy(alpha = 0.12f), FormaIcono),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = tinte,
            modifier = Modifier.size(tamano * 0.5f)
        )
    }
}

/** Colores (fondo y texto) de un [TipoEstado] para el modo activo. */
@Composable
fun colorDeEstado(tipo: TipoEstado): Pair<Color, Color> {
    val colores = LocalColoresApp.current
    return when (tipo) {
        TipoEstado.EXITO -> colores.exitoFondo to colores.exitoTexto
        TipoEstado.ALERTA -> colores.alertaFondo to colores.alertaTexto
        TipoEstado.PELIGRO -> colores.peligroFondo to colores.peligroTexto
        TipoEstado.INFO -> colores.infoFondo to colores.infoTexto
        TipoEstado.NEUTRO -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/** Indicador de estado: pastilla con el color del estado, con punto o ícono. */
@Composable
fun Insignia(
    texto: String,
    tipo: TipoEstado,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    val (fondo, tinte) = colorDeEstado(tipo)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = tinte,
                modifier = Modifier.size(15.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(tinte)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = tinte,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Verdes de la marca para los botones: igual en modo claro y oscuro. */
val VerdeBotonClaro = Color(0xFF4A9B5E)
val VerdeBotonMedio = Color(0xFF2B6E3D)
val VerdeBotonSombra = Color(0xFF0E3318)
val VerdeBotonPastel = Color(0xFF9ED9A8)

private const val HUNDIDO_X = 3f
private const val HUNDIDO_Y = 4f

/**
 * Botón con relieve: una cara de color sobre una sombra sólida desplazada hacia abajo
 * y a la derecha. Al presionarlo la cara baja hasta la sombra, como un botón físico.
 */
@Composable
private fun BotonRelieve(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier,
    icono: ImageVector?,
    habilitado: Boolean,
    alto: Dp,
    cara: Brush,
    borde: Color,
    sombra: Color,
    contenido: Color
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val hundido by animateFloatAsState(
        targetValue = if (presionado && habilitado) 1f else 0f,
        label = "hundido"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto + HUNDIDO_Y.dp)
            .clickable(
                interactionSource = interaccion,
                indication = null,
                enabled = habilitado,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        // Sombra sólida
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(start = HUNDIDO_X.dp, top = HUNDIDO_Y.dp)
                .clip(FormaControl)
                .background(sombra)
        )
        // Cara del botón
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(end = HUNDIDO_X.dp, bottom = HUNDIDO_Y.dp)
                .offset(x = (HUNDIDO_X * hundido).dp, y = (HUNDIDO_Y * hundido).dp)
                .clip(FormaControl)
                .background(cara)
                .border(1.5.dp, borde, FormaControl)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icono != null) {
                Icon(imageVector = icono, contentDescription = null, tint = contenido, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                color = contenido,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Colores de un botón deshabilitado: plano y apagado, sin el verde de la marca. */
@Composable
private fun coloresDeshabilitado(): Triple<Brush, Color, Color> = Triple(
    SolidColor(MaterialTheme.colorScheme.surfaceVariant),
    MaterialTheme.colorScheme.outlineVariant,
    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
)

/** Botón principal: cara en degradado verde claro a verde medio, sobre sombra verde oscuro. */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true
) {
    val (caraApagada, bordeApagado, textoApagado) = coloresDeshabilitado()
    BotonRelieve(
        texto = texto,
        onClick = onClick,
        modifier = modifier,
        icono = icono,
        habilitado = habilitado,
        alto = 54.dp,
        cara = if (habilitado) Brush.verticalGradient(listOf(VerdeBotonClaro, VerdeBotonMedio)) else caraApagada,
        borde = if (habilitado) VerdeBotonSombra else bordeApagado,
        sombra = if (habilitado) VerdeBotonSombra else bordeApagado,
        contenido = if (habilitado) Color.White else textoApagado
    )
}

/** Botón secundario: cara clara con borde verde, sobre sombra verde pastel. */
@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true
) {
    val oscuro = temaOscuro()
    val (caraApagada, bordeApagado, textoApagado) = coloresDeshabilitado()
    BotonRelieve(
        texto = texto,
        onClick = onClick,
        modifier = modifier,
        icono = icono,
        habilitado = habilitado,
        alto = 50.dp,
        cara = if (habilitado) SolidColor(MaterialTheme.colorScheme.surface) else caraApagada,
        borde = if (habilitado) MaterialTheme.colorScheme.primary else bordeApagado,
        sombra = when {
            !habilitado -> bordeApagado
            oscuro -> VerdeBotonMedio
            else -> VerdeBotonPastel
        },
        contenido = if (habilitado) MaterialTheme.colorScheme.primary else textoApagado
    )
}

/** Botón para acciones delicadas, como cerrar sesión: borde y sombra en el color de error. */
@Composable
fun BotonPeligro(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    val error = MaterialTheme.colorScheme.error
    BotonRelieve(
        texto = texto,
        onClick = onClick,
        modifier = modifier,
        icono = icono,
        habilitado = true,
        alto = 50.dp,
        cara = SolidColor(MaterialTheme.colorScheme.surface),
        borde = error,
        sombra = error.copy(alpha = 0.35f),
        contenido = error
    )
}

/** Estado vacío: ícono con anillo, título en serif y descripción centrados. */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            IconoContenedor(icono = icono, tamano = 68.dp)
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = descripcion,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Fila de ajuste o de lista: ícono, título, descripción y un extremo opcional. */
@Composable
fun FilaAjuste(
    icono: ImageVector,
    titulo: String,
    descripcion: String? = null,
    onClick: (() -> Unit)? = null,
    extremo: @Composable () -> Unit = {}
) {
    val contenido: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconoContenedor(icono = icono, tamano = 42.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (descripcion != null) {
                    Text(
                        text = descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            extremo()
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = Color.Transparent,
            shape = FormaControl
        ) { contenido() }
    } else {
        contenido()
    }
}

/** Barra de progreso con el color indicado. [valor] va de 0 a 1. */
@Composable
fun BarraProgreso(valor: Float, color: Color, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { valor.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50)),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
}

/** Separador fino usado dentro de tarjetas. */
@Composable
fun SeparadorSuave(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        color = MaterialTheme.colorScheme.outlineVariant,
        thickness = 1.dp
    )
}

/** Dato con etiqueta pequeña en mayúsculas arriba y valor destacado abajo. */
@Composable
fun DatoEtiquetado(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = etiqueta.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
