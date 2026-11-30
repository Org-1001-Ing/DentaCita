package com.example.dentacita.ui.citas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.claveNombre
import com.example.dentacita.ui.componentes.Avatar
import com.example.dentacita.ui.componentes.BarraSuperior
import com.example.dentacita.ui.componentes.EstadoChip
import com.example.dentacita.ui.componentes.EstadoVacio
import com.example.dentacita.ui.theme.BrandGradient
import com.example.dentacita.ui.theme.Leaf
import com.example.dentacita.ui.theme.Mint
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.abrirWhatsApp
import com.example.dentacita.util.agregarACalendario
import com.example.dentacita.util.compartirTexto
import com.example.dentacita.util.cuentaRegresiva
import com.example.dentacita.util.formato
import com.example.dentacita.util.formatoLargo
import com.example.dentacita.util.llamar
import com.example.dentacita.util.mensajeRecordatorio
import com.example.dentacita.util.minutosATexto
import com.example.dentacita.util.moneda
import com.example.dentacita.util.textoCompartir

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetalleCitaScreen(
    vm: CitasViewModel,
    id: String,
    onBack: () -> Unit,
    onEditar: () -> Unit,
    onReagendar: (String) -> Unit,
    onVerPaciente: (String) -> Unit
) {
    val agenda by vm.agenda.collectAsState()
    val perfil by vm.perfil.collectAsState()
    val consultorio = perfil?.consultorio.orEmpty()
    val cita = agenda.lista.find { it.id == id }
    val contexto = LocalContext.current
    var confirmarEliminar by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BarraSuperior("Detalle de la cita", onBack) {
                if (cita != null) {
                    IconButton(onClick = { contexto.compartirTexto(textoCompartir(cita, consultorio)) }) {
                        Icon(Icons.Rounded.Share, "Compartir")
                    }
                    IconButton(onClick = onEditar) { Icon(Icons.Rounded.Edit, "Editar") }
                    IconButton(onClick = { confirmarEliminar = true }) { Icon(Icons.Rounded.Delete, "Eliminar") }
                }
            }
        }
    ) { padding ->
        if (cita == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (agenda.cargando) androidx.compose.material3.CircularProgressIndicator()
                else EstadoVacio(Icons.Rounded.EventBusy, "Cita no encontrada", "Es posible que se haya eliminado.")
            }
            return@Scaffold
        }

        val fh = cita.fechaHora.aFechaHora()
        val historial = agenda.lista.count { it.paciente.claveNombre() == cita.paciente.claveNombre() }

        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta principal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(BrandGradient)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Avatar(cita.paciente, tamano = 60.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            cita.paciente,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(cita.motivo, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
                    }
                    EstadoChip(cita.estado, Modifier.clip(CircleShape).background(Color.White))
                }
                if (cita.activa) {
                    Text(cuentaRegresiva(fh), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Mint)
                }
            }

            // Acciones rápidas
            if (cita.telefono.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccionGrande(Icons.Rounded.Call, "Llamar", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                        contexto.llamar(cita.telefono)
                    }
                    AccionGrande(Icons.AutoMirrored.Rounded.Chat, "WhatsApp", Leaf, Modifier.weight(1f)) {
                        contexto.abrirWhatsApp(cita.telefono, mensajeRecordatorio(cita, consultorio))
                    }
                    AccionGrande(Icons.Rounded.CalendarMonth, "Calendario", MaterialTheme.colorScheme.secondary, Modifier.weight(1f)) {
                        contexto.agregarACalendario(cita, consultorio)
                    }
                }
            }

            // Información
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    FilaDato(Icons.Rounded.CalendarMonth, "Fecha", fh.toLocalDate().formatoLargo())
                    FilaDato(Icons.Rounded.Schedule, "Hora", "${fh.toLocalTime().formato()} – ${cita.fin.aFechaHora().toLocalTime().formato()}")
                    FilaDato(Icons.Rounded.Timer, "Duración", minutosATexto(cita.duracionMin))
                    FilaDato(Icons.Rounded.MedicalServices, "Motivo", cita.motivo)
                    if (cita.costo > 0) FilaDato(Icons.Rounded.AttachMoney, "Costo", cita.costo.moneda())
                    if (cita.telefono.isNotBlank()) FilaDato(Icons.Rounded.Phone, "Teléfono", cita.telefono)
                    if (cita.notas.isNotBlank()) FilaDato(Icons.AutoMirrored.Rounded.Notes, "Notas", cita.notas, ultima = true)
                }
            }

            // Cambiar estado
            Text("Estado de la cita", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                EstadoCita.entries.forEachIndexed { i, e ->
                    SegmentedButton(
                        selected = cita.estado == e,
                        onClick = { vm.cambiarEstado(cita, e) },
                        shape = SegmentedButtonDefaults.itemShape(i, EstadoCita.entries.size),
                        label = { Text(e.etiqueta, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Paciente
            Card(
                onClick = { onVerPaciente(cita.paciente) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Historial del paciente", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            if (historial == 1) "Esta es su primera cita registrada" else "$historial citas registradas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onReagendar(cita.paciente) }) {
                    Icon(Icons.Rounded.EventRepeat, null, Modifier.size(18.dp))
                    Text("  Agendar siguiente cita")
                }
            }
        }
    }

    if (confirmarEliminar && cita != null) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar cita") },
            text = { Text("¿Eliminar la cita de ${cita.paciente}? Podrás deshacerlo unos segundos.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    vm.eliminar(cita)
                    onBack()
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AccionGrande(icono: ImageVector, texto: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icono, null, tint = color)
        Text(texto, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FilaDato(icono: ImageVector, etiqueta: String, valor: String, ultima: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icono, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (!ultima) HorizontalDivider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}
