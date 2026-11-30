package com.example.dentacita.ui.auth

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.dentacita.ui.componentes.clickableSinRipple
import com.example.dentacita.ui.theme.Amber
import com.example.dentacita.ui.theme.Coral
import com.example.dentacita.ui.theme.Leaf

/** 0..4 según longitud, mayúsculas, números y símbolos. */
private fun fuerzaContrasena(p: String): Int {
    if (p.isEmpty()) return 0
    var puntos = 0
    if (p.length >= 6) puntos++
    if (p.length >= 10) puntos++
    if (p.any { it.isUpperCase() } && p.any { it.isLowerCase() }) puntos++
    if (p.any { it.isDigit() } && p.any { !it.isLetterOrDigit() }) puntos++
    return puntos.coerceIn(1, 4)
}

@Composable
fun RegistroScreen(vm: AuthViewModel, onRegistrado: () -> Unit, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val foco = LocalFocusManager.current

    var nombre by rememberSaveable { mutableStateOf("") }
    var consultorio by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    var intento by remember { mutableStateOf(false) }

    val errNombre = intento && nombre.isBlank()
    val errCorreo = intento && !correoValido(correo)
    val errContrasena = intento && contrasena.length < 6
    val errConfirmar = intento && confirmar != contrasena

    fun registrar() {
        intento = true
        foco.clearFocus()
        if (nombre.isNotBlank() && correoValido(correo) && contrasena.length >= 6 && confirmar == contrasena) {
            vm.registrar(nombre, consultorio, correo, contrasena, onRegistrado)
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
        Box {
            EncabezadoAuth("Crea tu cuenta", "Tus citas se guardan seguras en la nube", alto = 200)
            IconButton(
                onClick = onVolver,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-28).dp)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MensajeAuth(ui.error, esError = true)

            val siguiente = { foco.moveFocus(FocusDirection.Down); Unit }
            CampoTexto(
                nombre, { nombre = it }, "Tu nombre (Dr./Dra.)", Icons.Rounded.Person,
                error = if (errNombre) "Campo obligatorio" else null, onIme = siguiente
            )
            CampoTexto(consultorio, { consultorio = it }, "Nombre del consultorio (opcional)", Icons.Rounded.Business, onIme = siguiente)
            CampoCorreo(correo, { correo = it; vm.limpiarMensajes() }, errCorreo, siguiente)
            CampoContrasena(
                contrasena, { contrasena = it }, "Contraseña",
                error = if (errContrasena) "Mínimo 6 caracteres" else null,
                imeAction = ImeAction.Next, onIme = siguiente
            )
            MedidorFuerza(contrasena)
            CampoContrasena(
                confirmar, { confirmar = it }, "Confirmar contraseña",
                error = if (errConfirmar) "Las contraseñas no coinciden" else null,
                imeAction = ImeAction.Done, onIme = { registrar() }
            )

            BotonPrincipal(
                texto = if (ui.cargando) "Creando cuenta..." else "Crear cuenta",
                cargando = ui.cargando,
                onClick = { registrar() }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("¿Ya tienes cuenta? ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Inicia sesión",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickableSinRipple(onVolver)
                )
            }
        }
    }
}

@Composable
private fun MedidorFuerza(contrasena: String) {
    if (contrasena.isEmpty()) return
    val fuerza = fuerzaContrasena(contrasena)
    val (texto, color) = when (fuerza) {
        1 -> "Débil" to Coral
        2 -> "Regular" to Amber
        3 -> "Buena" to Leaf
        else -> "Excelente" to Leaf
    }
    val progreso by animateFloatAsState(fuerza / 4f, label = "fuerza")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progreso)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(texto, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.SemiBold)
    }
}
