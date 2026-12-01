package com.yldefonso.ojodchakra.screens.parcelas

import com.yldefonso.ojodchakra.clima.RiesgoClimaChip
import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yldefonso.ojodchakra.data.model.ParcelaConConteo
import com.yldefonso.ojodchakra.ui.componentes.BotonPrincipal
import com.yldefonso.ojodchakra.ui.componentes.BotonSecundario
import com.yldefonso.ojodchakra.ui.componentes.EncabezadoPantalla
import com.yldefonso.ojodchakra.ui.componentes.EstadoVacio
import com.yldefonso.ojodchakra.ui.componentes.IconoContenedor
import com.yldefonso.ojodchakra.ui.componentes.Insignia
import com.yldefonso.ojodchakra.ui.componentes.Tarjeta
import com.yldefonso.ojodchakra.ui.componentes.TipoEstado
import com.yldefonso.ojodchakra.util.FormatoParcela
import com.yldefonso.ojodchakra.util.UbicacionHelper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun ParcelasScreen(
    onBack: (() -> Unit)?,
    onRegistrar: () -> Unit,
    onParcelaClick: ((String) -> Unit)? = null,
    onVerDetalle: ((String) -> Unit)? = null,
    onSinParcela: (() -> Unit)? = null,
    onVerMapa: (() -> Unit)? = null,
    titulo: String = "Mis parcelas",
    viewModel: ParcelasViewModel = viewModel()
) {
    val parcelas by viewModel.parcelas.collectAsState()
    val lista = parcelas
    // El mapa solo se ofrece con internet
    val hayInternet = onVerMapa != null && UbicacionHelper.hayInternet(LocalContext.current)

    val subtitulo = when {
        lista == null -> "Cargando..."
        onParcelaClick != null -> "Elige dónde vas a escanear"
        lista.size == 1 -> "1 parcela registrada"
        else -> "${lista.size} parcelas registradas"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EncabezadoPantalla(
            titulo = titulo,
            subtitulo = subtitulo,
            onVolver = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (hayInternet) {
                BotonSecundario(
                    texto = "Ver parcelas en el mapa",
                    onClick = { onVerMapa?.invoke() },
                    icono = IconosOjoD.Mapa
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    lista == null -> CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    lista.isEmpty() -> EstadoVacio(
                        icono = IconosOjoD.Parcela,
                        titulo = "Aún no tienes parcelas",
                        descripcion = "Registra tu primera parcela para asociar cada diagnóstico al lugar correcto.",
                        modifier = Modifier.align(Alignment.Center)
                    )

                    // El relleno deja ver la sombra de la primera y la última tarjeta
                    else -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp)
                    ) {
                        items(lista, key = { it.parcela.id }) { item ->
                            ParcelaItem(
                                item = item,
                                onClick = (onParcelaClick ?: onVerDetalle)?.let { clic -> { clic(item.parcela.id) } }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Solo aparece en modo selección
            if (onSinParcela != null) {
                BotonSecundario(
                    texto = "Escanear sin parcela",
                    onClick = onSinParcela
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            BotonPrincipal(
                texto = "Registrar parcela",
                onClick = onRegistrar,
                icono = IconosOjoD.Mas
            )
        }
    }
}

@Composable
private fun ParcelaItem(item: ParcelaConConteo, onClick: (() -> Unit)?) {
    val parcela = item.parcela
    val total = item.totalDiagnosticos

    Tarjeta(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        padding = 18.dp
    ) {
        // Encabezado: ícono, nombre en serif y cultivo
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconoContenedor(icono = IconosOjoD.Parcela, tamano = 52.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = parcela.nombre,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "CULTIVO · ${parcela.cultivo.ifBlank { "Sin definir" }.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Datos en bloques con aire entre ellos
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DatoMini(
                icono = IconosOjoD.Mapa,
                etiqueta = "Referencia",
                valor = parcela.referencia.ifBlank { "Sin referencia" },
                modifier = Modifier.weight(1f)
            )
            DatoMini(
                icono = IconosOjoD.Historial,
                etiqueta = "Diagnósticos",
                valor = total.toString(),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        DatoMini(
            icono = IconosOjoD.Gps,
            etiqueta = "Ubicación",
            valor = if (parcela.tieneCoordenadas) {
                FormatoParcela.coordenadas(parcela.latitud, parcela.longitud)
            } else {
                "Sin ubicación"
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Pie: riesgo por clima y acceso al detalle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (parcela.tieneCoordenadas) {
                    RiesgoClimaChip(parcelaId = parcela.id)
                } else {
                    Insignia(texto = "Sin ubicación", tipo = TipoEstado.NEUTRO)
                }
            }
            if (onClick != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ver detalle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = IconosOjoD.Siguiente,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/** Bloque de dato: ícono verde, nombre en mayúsculas pequeñas y valor debajo. */
@Composable
private fun DatoMini(
    icono: ImageVector,
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = etiqueta.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
