package com.example.dentacita.ui.perfil

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dentacita.contenedor
import com.example.dentacita.data.prefs.ModoTema
import com.example.dentacita.data.prefs.OPCIONES_AVISO
import com.example.dentacita.notificaciones.mostrarNotificacion
import com.example.dentacita.notificaciones.notificacionesPermitidas
import com.example.dentacita.ui.citas.CitasViewModel
import com.example.dentacita.ui.componentes.Avatar
import com.example.dentacita.ui.componentes.EncabezadoGradiente
import com.example.dentacita.util.minutosATexto

@Composable
fun PerfilScreen(vm: CitasViewModel) {
    val contexto = LocalContext.current
    val prefs = contexto.contenedor.preferencias
    val perfil by vm.perfil.collectAsState()
    val nombre by vm.nombreUsuario.collectAsState()
    val agenda by vm.agenda.collectAsState()
    val tema by prefs.tema.collectAsState()
    val recordatorios by prefs.recordatoriosActivos.collectAsState()
    val minutos by prefs.minutosAntes.collectAsState()

    var editar by remember { mutableStateOf(false) }
    var confirmarSalir by remember { mutableStateOf(false) }
    var confirmarClave by remember { mutableStateOf(false) }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) prefs.cambiarRecordatorios(true)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EncabezadoGradiente {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Avatar(nombre.ifBlank { "?" }, tamano = 72.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            nombre.ifBlank { "Mi perfil" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            perfil?.consultorio?.ifBlank { null } ?: "Agrega el nombre de tu consultorio",
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            perfil?.correo?.ifBlank { null } ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    IconButton(
                        onClick = { editar = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) { Icon(Icons.Rounded.Edit, "Editar perfil", tint = Color.White) }
                }
                Text(
                    if (vm.modoLocal) "📱 Modo local: ${agenda.lista.size} citas guardadas en este teléfono"
                    else "☁ ${agenda.lista.size} citas sincronizadas con Firebase",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            // ---------- Apariencia ----------
            Grupo("Apariencia") {
                Fila(Icons.Rounded.DarkMode, "Tema de la app")
                SingleChoiceSegmentedButtonRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ModoTema.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = tema == m,
                            onClick = { prefs.cambiarTema(m) },
                            shape = SegmentedButtonDefaults.itemShape(i, ModoTema.entries.size),
                            label = { Text(m.etiqueta) }
                        )
                    }
                }
            }

            // ---------- Recordatorios ----------
            Grupo("Recordatorios") {
                Fila(
                    Icons.Rounded.Notifications, "Avisarme antes de cada cita",
                    subtitulo = if (recordatorios) "Activados" else "Desactivados"
                ) {
                    Switch(
                        checked = recordatorios,
                        onCheckedChange = { activar ->
                            if (activar && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !notificacionesPermitidas(contexto)
                            ) permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else prefs.cambiarRecordatorios(activar)
                        }
                    )
                }
                if (recordatorios) {
                    Separador()
                    Fila(Icons.Rounded.Timer, "Anticipación", subtitulo = "${minutosATexto(minutos)} antes")
                    Row(
                        Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OPCIONES_AVISO.forEach { m ->
                            FilterChip(selected = minutos == m, onClick = { prefs.cambiarMinutosAntes(m) }, label = { Text(minutosATexto(m)) })
                        }
                    }
                    Separador()
                    Fila(
                        Icons.Rounded.NotificationsActive, "Probar notificación",
                        subtitulo = "Envía un aviso de ejemplo ahora",
                        onClick = {
                            if (!notificacionesPermitidas(contexto) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                mostrarNotificacion(contexto, "prueba", "¡Así se verán tus recordatorios! 🦷", "Limpieza con Ana López a las 10:00 a. m.")
                            }
                        }
                    )
                }
            }

            // ---------- Cuenta ----------
            Grupo("Cuenta") {
                Fila(Icons.Rounded.Person, "Editar nombre y consultorio", onClick = { editar = true })
                Separador()
                if (vm.modoLocal) {
                    Fila(
                        Icons.Rounded.CloudOff, "Modo local (sin Firebase)",
                        subtitulo = "Tus citas se guardan solo en este teléfono y se pierden si desinstalas la app. " +
                                "Agrega app/google-services.json para activar cuentas y respaldo en la nube."
                    )
                } else {
                    Fila(Icons.Rounded.Key, "Cambiar contraseña", subtitulo = "Te enviaremos un enlace por correo", onClick = { confirmarClave = true })
                    Separador()
                    Fila(Icons.AutoMirrored.Rounded.Logout, "Cerrar sesión", color = MaterialTheme.colorScheme.error, onClick = { confirmarSalir = true })
                }
            }

            Grupo("Acerca de") {
                Fila(Icons.Rounded.Info, "DentaCita 2.0", subtitulo = if (vm.modoLocal) "Agenda dental · Modo local" else "Agenda dental con Firebase · Funciona sin conexión")
            }
        }
    }

    if (editar) {
        DialogoPerfil(
            nombreInicial = nombre,
            consultorioInicial = perfil?.consultorio.orEmpty(),
            onGuardar = { n, c -> vm.actualizarPerfil(n, c); editar = false },
            onCerrar = { editar = false }
        )
    }
    if (confirmarSalir) {
        AlertDialog(
            onDismissRequest = { confirmarSalir = false },
            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, null) },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tus citas quedan guardadas en la nube. Los recordatorios de este teléfono se desactivarán.") },
            confirmButton = { TextButton(onClick = { confirmarSalir = false; vm.cerrarSesion() }) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = { confirmarSalir = false }) { Text("Cancelar") } }
        )
    }
    if (confirmarClave) {
        AlertDialog(
            onDismissRequest = { confirmarClave = false },
            icon = { Icon(Icons.Rounded.Key, null) },
            title = { Text("Cambiar contraseña") },
            text = { Text("Enviaremos un enlace a ${perfil?.correo?.ifBlank { null } ?: "tu correo"} para que crees una contraseña nueva.") },
            confirmButton = { TextButton(onClick = { confirmarClave = false; vm.enviarCorreoContrasena() }) { Text("Enviar") } },
            dismissButton = { TextButton(onClick = { confirmarClave = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun DialogoPerfil(
    nombreInicial: String,
    consultorioInicial: String,
    onGuardar: (String, String) -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by remember { mutableStateOf(nombreInicial) }
    var consultorio by remember { mutableStateOf(consultorioInicial) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    nombre, { nombre = it }, label = { Text("Tu nombre") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null) }, singleLine = true, shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    consultorio, { consultorio = it }, label = { Text("Consultorio") },
                    leadingIcon = { Icon(Icons.Rounded.Business, null) }, singleLine = true, shape = RoundedCornerShape(16.dp)
                )
            }
        },
        confirmButton = { TextButton(enabled = nombre.isNotBlank(), onClick = { onGuardar(nombre, consultorio) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun Grupo(titulo: String, contenido: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            titulo.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp)
        )
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            Column(Modifier.padding(vertical = 6.dp)) { contenido() }
        }
    }
}

@Composable
private fun Fila(
    icono: ImageVector,
    titulo: String,
    subtitulo: String? = null,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icono, null, Modifier.size(20.dp),
                tint = if (color == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.primary else color
            )
        }
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge, color = color)
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun Separador() =
    HorizontalDivider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
