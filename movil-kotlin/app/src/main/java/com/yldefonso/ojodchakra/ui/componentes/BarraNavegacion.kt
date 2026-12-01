package com.yldefonso.ojodchakra.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD

/** Un apartado de la barra inferior: la ruta de navegación, su nombre y su ícono. */
data class DestinoBarra(val ruta: String, val texto: String, val icono: ImageVector)

/** Apartados de la barra inferior. El botón central de escanear va aparte. */
val DESTINOS_BARRA = listOf(
    DestinoBarra("home", "Inicio", IconosOjoD.Inicio),
    DestinoBarra("parcelas", "Parcelas", IconosOjoD.Parcela),
    DestinoBarra("history", "Historial", IconosOjoD.Historial),
    DestinoBarra("ajustes", "Perfil", IconosOjoD.Perfil)
)

/** Rutas que muestran la barra inferior. */
val RUTAS_CON_BARRA: Set<String> = DESTINOS_BARRA.map { it.ruta }.toSet()

/**
 * Barra inferior flotante: cápsula con sombra, dos apartados a cada lado
 * y en el centro un botón redondo y elevado para escanear una hoja.
 */
@Composable
fun BarraNavegacion(
    rutaActual: String?,
    onIr: (String) -> Unit,
    onEscanear: () -> Unit
) {
    val forma = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .sombraSuave(forma, elevacion = 18.dp)
                .background(MaterialTheme.colorScheme.surface, forma)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f), forma)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DESTINOS_BARRA.take(2).forEach { destino ->
                ItemBarra(destino, seleccionado = rutaActual == destino.ruta, onClick = { onIr(destino.ruta) })
            }
            BotonEscanearBarra(onEscanear)
            DESTINOS_BARRA.drop(2).forEach { destino ->
                ItemBarra(destino, seleccionado = rutaActual == destino.ruta, onClick = { onIr(destino.ruta) })
            }
        }
    }
}

@Composable
private fun RowScope.ItemBarra(destino: DestinoBarra, seleccionado: Boolean, onClick: () -> Unit) {
    val colorActivo = MaterialTheme.colorScheme.primary
    val colorInactivo = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .semantics { selected = seleccionado }
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 46.dp, height = 28.dp)
                .clip(RoundedCornerShape(50))
                .background(if (seleccionado) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = destino.icono,
                contentDescription = null,
                tint = if (seleccionado) MaterialTheme.colorScheme.onPrimaryContainer else colorInactivo,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = destino.texto,
            style = MaterialTheme.typography.labelMedium,
            color = if (seleccionado) colorActivo else colorInactivo,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Botón central: círculo verde que sobresale de la barra, con un anillo del color de la barra. */
@Composable
private fun RowScope.BotonEscanearBarra(onEscanear: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
    ) {
        // Sombra sólida en verde oscuro, igual que la de los botones principales
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = 2.dp, y = (-20).dp)
                .size(62.dp)
                .clip(CircleShape)
                .background(VerdeBotonSombra)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-24).dp)
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(VerdeBotonClaro, VerdeBotonMedio)))
                .border(1.5.dp, VerdeBotonSombra, CircleShape)
                .clickable(onClickLabel = "Escanear una hoja", role = Role.Button, onClick = onEscanear),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = IconosOjoD.Escanear,
                contentDescription = "Escanear una hoja",
                tint = Color.White,
                modifier = Modifier.size(27.dp)
            )
        }
        Text(
            text = "Escanear",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 9.dp)
        )
    }
}
