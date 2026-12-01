package com.yldefonso.ojodchakra.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Aviso superior: "Sin conexión" mientras no hay red, y "Conexión restablecida" por unos segundos al volver. */
@Composable
fun BannerConexion(conectado: Boolean) {
    var estabaSinConexion by remember { mutableStateOf(false) }
    var mostrarRecuperada by remember { mutableStateOf(false) }

    LaunchedEffect(conectado) {
        if (!conectado) {
            estabaSinConexion = true
            mostrarRecuperada = false
        } else if (estabaSinConexion) {
            mostrarRecuperada = true
            delay(3000)
            mostrarRecuperada = false
            estabaSinConexion = false
        }
    }

    AnimatedVisibility(visible = !conectado || mostrarRecuperada) {
        Surface(
            color = if (!conectado) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth().statusBarsPadding()
        ) {
            Text(
                text = if (!conectado) "Sin conexión. Puedes seguir usando la app; se enviará al volver la red."
                       else "Conexión restablecida",
                style = MaterialTheme.typography.labelLarge,
                color = if (!conectado) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}
