package com.example.dentacita.ui.citas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.ui.componentes.Avatar
import com.example.dentacita.ui.componentes.BotonContacto
import com.example.dentacita.ui.componentes.EstadoChip
import com.example.dentacita.ui.componentes.coloresEstado
import com.example.dentacita.ui.theme.Coral
import com.example.dentacita.ui.theme.Leaf
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.abrirWhatsApp
import com.example.dentacita.util.amPm
import com.example.dentacita.util.fechaCorta
import com.example.dentacita.util.horaCorta
import com.example.dentacita.util.limpiarTelefono
import com.example.dentacita.util.llamar
import com.example.dentacita.util.mensajeRecordatorio
import com.example.dentacita.util.minutosATexto
import kotlinx.coroutines.launch

/**
 * Tarjeta deslizable:
 *  → (derecha) marca como completada   ← (izquierda) elimina
 */
@Composable
fun TarjetaCitaDeslizable(
    cita: Cita,
    consultorio: String,
    mostrarFecha: Boolean,
    modifier: Modifier = Modifier,
    onAbrir: () -> Unit,
    onEditar: () -> Unit,
    onEstado: (EstadoCita) -> Unit,
    onEliminar: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val estado = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = estado,
        modifier = modifier,
        enableDismissFromStartToEnd = cita.activa,
        onDismiss = { valor ->
            when (valor) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onEstado(EstadoCita.COMPLETADA)
                    scope.launch { estado.reset() }
                }
                SwipeToDismissBoxValue.EndToStart -> onEliminar()
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        backgroundContent = {
            val direccion = estado.dismissDirection
            val (color, icono, texto) = when (direccion) {
                SwipeToDismissBoxValue.StartToEnd -> Triple(Leaf, Icons.Rounded.CheckCircle, "Completar")
                SwipeToDismissBoxValue.EndToStart -> Triple(Coral, Icons.Rounded.Delete, "Eliminar")
                SwipeToDismissBoxValue.Settled -> Triple(Color.Transparent, null, "")
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (direccion == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart
                else Alignment.CenterEnd
            ) {
                if (icono != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(icono, null, tint = Color.White)
                        Text(texto, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        TarjetaCita(cita, consultorio, mostrarFecha, onAbrir = onAbrir, onEditar = onEditar, onEstado = onEstado, onEliminar = onEliminar)
    }
}

@Composable
fun TarjetaCita(
    cita: Cita,
    consultorio: String,
    mostrarFecha: Boolean,
    modifier: Modifier = Modifier,
    onAbrir: () -> Unit,
    onEditar: () -> Unit,
    onEstado: (EstadoCita) -> Unit,
    onEliminar: () -> Unit
) {
    val fh = cita.fechaHora.aFechaHora()
    val acento = coloresEstado(cita.estado).acento
    val contexto = LocalContext.current
    val telefono = limpiarTelefono(cita.telefono)

    Card(
        onClick = onAbrir,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(acento)
            )
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Hora
                    Column(
                        modifier = Modifier
                            .width(66.dp)
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(fh.horaCorta(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text(fh.amPm(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Avatar(cita.paciente)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (mostrarFecha) {
                            Text(fh.fechaCorta(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            cita.paciente,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MedicalServices, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(cita.motivo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Rounded.Timer, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(3.dp))
                            Text(minutosATexto(cita.duracionMin), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(2.dp))
                        EstadoChip(cita.estado)
                    }

                    MenuCita(cita, onEditar, onEstado, onEliminar)
                }

                if (telefono.isNotBlank() && cita.activa) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 66.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BotonContacto(Icons.Rounded.Call, "Llamar", MaterialTheme.colorScheme.primary) {
                            contexto.llamar(telefono)
                        }
                        BotonContacto(Icons.AutoMirrored.Rounded.Chat, "Recordar", Leaf) {
                            contexto.abrirWhatsApp(telefono, mensajeRecordatorio(cita, consultorio))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MenuCita(
    cita: Cita,
    onEditar: () -> Unit,
    onEstado: (EstadoCita) -> Unit,
    onEliminar: () -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Editar / reprogramar") },
                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                onClick = { abierto = false; onEditar() }
            )
            if (cita.estado == EstadoCita.PENDIENTE) {
                DropdownMenuItem(
                    text = { Text("Paciente confirmó") },
                    leadingIcon = { Icon(Icons.Rounded.ThumbUp, null) },
                    onClick = { abierto = false; onEstado(EstadoCita.CONFIRMADA) }
                )
            }
            if (cita.activa) {
                DropdownMenuItem(
                    text = { Text("Marcar como completada") },
                    leadingIcon = { Icon(Icons.Rounded.CheckCircle, null) },
                    onClick = { abierto = false; onEstado(EstadoCita.COMPLETADA) }
                )
                DropdownMenuItem(
                    text = { Text("Cancelar cita") },
                    leadingIcon = { Icon(Icons.Rounded.Cancel, null) },
                    onClick = { abierto = false; onEstado(EstadoCita.CANCELADA) }
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Reactivar como pendiente") },
                    leadingIcon = { Icon(Icons.Rounded.Replay, null) },
                    onClick = { abierto = false; onEstado(EstadoCita.PENDIENTE) }
                )
            }
            DropdownMenuItem(
                text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { abierto = false; onEliminar() }
            )
        }
    }
}
