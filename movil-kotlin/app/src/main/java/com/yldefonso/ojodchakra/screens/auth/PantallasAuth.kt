package com.yldefonso.ojodchakra.screens.auth

import com.yldefonso.ojodchakra.ui.iconos.IconosOjoD

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yldefonso.ojodchakra.R
import com.yldefonso.ojodchakra.ui.componentes.BotonPrincipal
import com.yldefonso.ojodchakra.ui.componentes.BotonSecundario
import com.yldefonso.ojodchakra.ui.componentes.FondoHojas
import com.yldefonso.ojodchakra.ui.componentes.SeparadorSuave
import com.yldefonso.ojodchakra.ui.theme.VerdeBosque
import com.yldefonso.ojodchakra.ui.theme.VerdeBosqueMuyOscuro

@Composable
fun PantallaBienvenida(
    onIniciarSesion: () -> Unit,
    onRegistrarse: () -> Unit,
    onSinConexion: () -> Unit
) {
    PantallaAcceso(
        titulo = "OjoDChakra",
        subtitulo = "Diagnóstico de plagas en papa, con o sin señal.",
        centrado = true,
        pie = {
            SeparadorSuave(modifier = Modifier.padding(vertical = 4.dp))
            TextButton(
                onClick = onSinConexion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Usar sin conexión",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Puedes escanear sin cuenta. Tus datos se envían al servidor cuando inicies sesión.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        Text(
            text = "Bienvenido",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Inicia sesión para guardar tus parcelas y revisar tus diagnósticos con un agrónomo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        BotonPrincipal(
            texto = "Iniciar sesión",
            onClick = onIniciarSesion,
            modifier = Modifier.fillMaxWidth()
        )
        BotonSecundario(
            texto = "Crear cuenta",
            onClick = onRegistrarse,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PantallaLogin(
    onVolver: () -> Unit,
    onEntrar: (String?) -> Unit,
    onIrRegistro: () -> Unit
) {
    val vm: AuthViewModel = viewModel()
    var usuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }

    PantallaAcceso(
        titulo = "Iniciar sesión",
        subtitulo = "Entra con tu usuario para enviar tus datos",
        onVolver = onVolver
    ) {
        CampoAuth(usuario, { usuario = it }, "Usuario", icono = IconosOjoD.Perfil)
        CampoAuth(contrasena, { contrasena = it }, "Contraseña", contrasena = true, icono = IconosOjoD.Candado)
        vm.error?.let { MensajeError(it) }
        BotonPrincipal(
            texto = if (vm.cargando) "Entrando..." else "Entrar",
            onClick = { vm.iniciarSesion(usuario, contrasena, onEntrar) },
            modifier = Modifier.fillMaxWidth(),
            habilitado = !vm.cargando && usuario.isNotBlank() && contrasena.isNotBlank()
        )
        TextButton(
            onClick = onIrRegistro,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                "¿No tienes cuenta? Regístrate",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun PantallaRegistro(
    onVolver: () -> Unit,
    onRegistrado: () -> Unit
) {
    val vm: AuthViewModel = viewModel()
    var nombre by remember { mutableStateOf("") }
    var usuario by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }

    PantallaAcceso(
        titulo = "Crear cuenta",
        subtitulo = "Necesitas internet solo para crear tu cuenta",
        onVolver = onVolver
    ) {
        CampoAuth(nombre, { nombre = it }, "Nombre completo", icono = IconosOjoD.Perfil)
        CampoAuth(usuario, { usuario = it }, "Usuario (letras, números, . o _)", icono = IconosOjoD.Verificado)
        CampoAuth(
            valor = telefono,
            // Solo dígitos, máximo 9: un número de celular peruano
            alCambiar = { telefono = it.filter(Char::isDigit).take(9) },
            etiqueta = "Celular (9 dígitos)",
            tipo = KeyboardType.Phone,
            icono = IconosOjoD.Celular
        )
        CampoAuth(contrasena, { contrasena = it }, "Contraseña (mínimo 8 caracteres)", contrasena = true, icono = IconosOjoD.Candado)
        CampoAuth(confirmacion, { confirmacion = it }, "Repite la contraseña", contrasena = true, icono = IconosOjoD.Candado)
        vm.error?.let { MensajeError(it) }
        BotonPrincipal(
            texto = if (vm.cargando) "Creando cuenta..." else "Crear cuenta",
            onClick = { vm.registrar(usuario, contrasena, confirmacion, nombre, telefono) { onRegistrado() } },
            modifier = Modifier.fillMaxWidth(),
            habilitado = !vm.cargando
        )
    }
}

/**
 * Marco común de las pantallas de acceso: arriba la marca sobre verde con hojas, y abajo
 * un panel claro que sube como una hoja de papel con el formulario. En la bienvenida
 * ([centrado]) el panel queda pegado al borde inferior y arriba se muestra el lema.
 */
@Composable
private fun PantallaAcceso(
    titulo: String,
    subtitulo: String,
    onVolver: (() -> Unit)? = null,
    centrado: Boolean = false,
    pie: @Composable ColumnScope.() -> Unit = {},
    contenido: @Composable ColumnScope.() -> Unit
) {
    val panel = MaterialTheme.colorScheme.surface
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VerdeBosque, VerdeBosqueMuyOscuro)))
    ) {
        FondoHojas(modifier = Modifier.fillMaxSize(), color = Color.White)
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = if (centrado) 28.dp else 24.dp)
            ) {
                Box(modifier = Modifier.height(48.dp)) {
                    if (onVolver != null) {
                        IconButton(
                            onClick = onVolver,
                            modifier = Modifier
                                .offset(x = (-8).dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                        ) {
                            Icon(
                                imageVector = IconosOjoD.Volver,
                                contentDescription = "Volver",
                                tint = Color.White
                            )
                        }
                    }
                }
                Spacer(Modifier.height(if (centrado) 28.dp else 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_ojodchakra),
                        contentDescription = null,
                        modifier = Modifier
                            .size(if (centrado) 76.dp else 58.dp)
                            .border(3.dp, DoradoAcceso, CircleShape)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(6.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "OJODCHAKRA",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.height(22.dp))
                if (centrado) {
                    Text(
                        text = buildAnnotatedString {
                            append("Un ojo en\ncada ")
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = DoradoAcceso)) {
                                append("chakra")
                            }
                            append(".")
                        },
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                } else {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(DoradoAcceso)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
            // En la bienvenida el panel se ajusta a su contenido y queda abajo; en los formularios
            // ocupa todo el espacio restante hasta el borde, sin dejar huecos, y se desplaza por dentro
            if (centrado) Spacer(Modifier.weight(1f))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (centrado) Modifier else Modifier.weight(1f)),
                shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
                color = panel,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Asa del panel, como una hoja que se puede deslizar
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    contenido()
                    pie()
                }
            }
        }
    }
}

private val DoradoAcceso = Color(0xFFE8C26A)

@Composable
private fun MensajeError(texto: String) {
    Text(
        text = texto,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun CampoAuth(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    contrasena: Boolean = false,
    tipo: KeyboardType = KeyboardType.Text,
    icono: ImageVector? = null
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta, style = MaterialTheme.typography.bodyMedium) },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        leadingIcon = if (icono != null) {
            {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else null,
        trailingIcon = if (contrasena) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) IconosOjoD.OjoTachado else IconosOjoD.Ojo,
                        contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        visualTransformation = if (contrasena && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (contrasena) KeyboardType.Password else tipo
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
