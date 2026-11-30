package com.example.dentacita.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.dentacita.ui.componentes.clickableSinRipple
import com.example.dentacita.ui.theme.BrandGradient
import com.example.dentacita.ui.theme.Leaf
import com.example.dentacita.ui.theme.Mint
import com.example.dentacita.ui.theme.Teal

@Composable
fun LoginScreen(
    vm: AuthViewModel,
    onLoginExitoso: () -> Unit,
    onIrARegistro: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    val foco = LocalFocusManager.current

    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var intento by remember { mutableStateOf(false) }
    var dialogoRecuperar by remember { mutableStateOf(false) }

    val errorCorreo = intento && !correoValido(correo)
    val errorContrasena = intento && contrasena.length < 6

    fun entrar() {
        intento = true
        foco.clearFocus()
        if (correoValido(correo) && contrasena.length >= 6) {
            vm.iniciarSesion(correo, contrasena, onLoginExitoso)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
    ) {
        EncabezadoAuth("DentaCita", "Tu consultorio, siempre a tiempo")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-32).dp)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text("Bienvenido de nuevo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Inicia sesión para ver tu agenda",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            MensajeAuth(ui.error, esError = true)
            MensajeAuth(ui.aviso, esError = false)

            CampoCorreo(correo, { correo = it; vm.limpiarMensajes() }, errorCorreo) {
                foco.moveFocus(FocusDirection.Down)
            }
            CampoContrasena(
                valor = contrasena,
                onCambio = { contrasena = it; vm.limpiarMensajes() },
                etiqueta = "Contraseña",
                error = if (errorContrasena) "Mínimo 6 caracteres" else null,
                imeAction = ImeAction.Done,
                onIme = { entrar() }
            )

            Text(
                "¿Olvidaste tu contraseña?",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickableSinRipple { dialogoRecuperar = true }
                    .padding(4.dp)
            )

            BotonPrincipal(
                texto = if (ui.cargando) "Entrando..." else "Iniciar sesión",
                cargando = ui.cargando,
                onClick = { entrar() }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    "¿No tienes cuenta? ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Regístrate",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickableSinRipple {
                        vm.limpiarMensajes(); onIrARegistro()
                    }
                )
            }
        }
    }

    if (dialogoRecuperar) {
        DialogoRecuperar(
            correoInicial = correo,
            onEnviar = { vm.recuperar(it); dialogoRecuperar = false },
            onCerrar = { dialogoRecuperar = false }
        )
    }
}

@Composable
private fun DialogoRecuperar(correoInicial: String, onEnviar: (String) -> Unit, onCerrar: () -> Unit) {
    var correo by remember { mutableStateOf(correoInicial) }
    AlertDialog(
        onDismissRequest = onCerrar,
        icon = { Icon(Icons.Rounded.MarkEmailRead, null) },
        title = { Text("Recuperar contraseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Te enviaremos un enlace para crear una contraseña nueva.")
                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        confirmButton = {
            TextButton(enabled = correoValido(correo), onClick = { onEnviar(correo) }) { Text("Enviar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

// ---------- Piezas compartidas por Login y Registro ----------

@Composable
internal fun EncabezadoAuth(titulo: String, subtitulo: String, alto: Int = 300) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(alto.dp)
            .clip(RoundedCornerShape(bottomStart = 48.dp, bottomEnd = 48.dp))
            .background(BrandGradient)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.08f), size.width * 0.5f, Offset(size.width, 0f))
            drawCircle(Color.White.copy(alpha = 0.06f), size.width * 0.35f, Offset(0f, size.height * 0.9f))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (alto >= 260) IlustracionLogin()
            Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
internal fun MensajeAuth(texto: String?, esError: Boolean) {
    AnimatedVisibility(visible = texto != null) {
        val fondo = if (esError) MaterialTheme.colorScheme.errorContainer else Leaf.copy(alpha = 0.15f)
        val color = if (esError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(fondo)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (esError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                null,
                tint = if (esError) MaterialTheme.colorScheme.error else Leaf
            )
            Text(texto.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = color)
        }
    }
}

@Composable
internal fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String? = null,
    teclado: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onIme: () -> Unit = {}
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, null) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = teclado, imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { onIme() }),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun CampoCorreo(valor: String, onCambio: (String) -> Unit, conError: Boolean, onIme: () -> Unit) =
    CampoTexto(
        valor, onCambio, "Correo electrónico", Icons.Rounded.Email,
        error = if (conError) "Ingresa un correo válido" else null,
        teclado = KeyboardType.Email, onIme = onIme
    )

@Composable
internal fun CampoContrasena(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    error: String?,
    imeAction: ImeAction,
    onIme: () -> Unit
) {
    var ver by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(Icons.Rounded.Lock, null) },
        trailingIcon = {
            IconButton(onClick = { ver = !ver }) {
                Icon(
                    if (ver) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (ver) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (ver) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { onIme() }),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun BotonPrincipal(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        AnimatedVisibility(visible = cargando) {
            Row {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.size(10.dp))
            }
        }
        Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun IlustracionLogin() {
    // Pequeña animación de "flotar" para las insignias
    val transicion = rememberInfiniteTransition(label = "flotar")
    val dy by transicion.animateFloat(
        initialValue = -4f, targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "dy"
    )

    Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(color = Color.White.copy(alpha = 0.18f), radius = size.minDimension / 2)
        }
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.dp, Mint, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MedicalServices, null, tint = Teal, modifier = Modifier.size(48.dp))
        }
        Insignia(Icons.Rounded.CalendarMonth, MaterialTheme.colorScheme.tertiary, 36, Modifier.offset(x = (-58).dp, y = (-38 + dy).dp))
        Insignia(Icons.Rounded.CheckCircle, Leaf, 32, Modifier.offset(x = 56.dp, y = (42 - dy).dp))
    }
}

@Composable
private fun Insignia(icono: ImageVector, tint: Color, tam: Int, modifier: Modifier) {
    Box(
        modifier = modifier
            .size(tam.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
