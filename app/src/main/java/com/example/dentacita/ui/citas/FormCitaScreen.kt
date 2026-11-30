package com.example.dentacita.ui.citas

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.DURACIONES
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.MOTIVOS
import com.example.dentacita.data.model.agruparPacientes
import com.example.dentacita.data.model.claveNombre
import com.example.dentacita.ui.componentes.Avatar
import com.example.dentacita.ui.componentes.BarraSuperior
import com.example.dentacita.ui.theme.Amber
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.aMillis
import com.example.dentacita.util.formato
import com.example.dentacita.util.formatoLargo
import com.example.dentacita.util.minutosATexto
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

/** Horario del consultorio para sugerir espacios libres. */
private val HORARIO = (9 * 60 until 19 * 60 step 30).map { LocalTime.of(it / 60, it % 60) }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormCitaScreen(
    vm: CitasViewModel,
    id: String?,
    pacienteInicial: String?,
    fechaInicial: LocalDate?,
    onBack: () -> Unit
) {
    val agenda by vm.agenda.collectAsState()
    val citas = agenda.lista
    val existente = id?.let { i -> citas.find { it.id == i } }
    val esNueva = id == null

    var paciente by rememberSaveable { mutableStateOf(pacienteInicial.orEmpty()) }
    var telefono by rememberSaveable { mutableStateOf("") }
    var motivo by rememberSaveable { mutableStateOf(MOTIVOS.first()) }
    var notas by rememberSaveable { mutableStateOf("") }
    var costo by rememberSaveable { mutableStateOf("") }
    var duracion by rememberSaveable { mutableStateOf(30) }
    var fecha by rememberSaveable { mutableStateOf(fechaInicial) }
    var hora by rememberSaveable { mutableStateOf<LocalTime?>(null) }
    var intento by remember { mutableStateOf(false) }
    var mostrarFecha by remember { mutableStateOf(false) }
    var mostrarHora by remember { mutableStateOf(false) }
    var confirmarSalida by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }
    var cargado by rememberSaveable { mutableStateOf(false) }
    var cambios by rememberSaveable { mutableStateOf(false) }

    // Para pacientes conocidos: completa el teléfono automáticamente
    val pacientes = remember(citas) { citas.agruparPacientes() }
    LaunchedEffect(pacienteInicial, pacientes) {
        if (esNueva && pacienteInicial != null && telefono.isBlank()) {
            pacientes.find { it.nombre.claveNombre() == pacienteInicial.claveNombre() }?.let { telefono = it.telefono }
        }
    }

    // Al editar, llena los campos una sola vez
    LaunchedEffect(existente) {
        if (existente != null && !cargado) {
            val fh = existente.fechaHora.aFechaHora()
            paciente = existente.paciente
            telefono = existente.telefono
            motivo = existente.motivo
            notas = existente.notas
            duracion = existente.duracionMin
            costo = if (existente.costo > 0) existente.costo.toBigDecimal().stripTrailingZeros().toPlainString() else ""
            fecha = fh.toLocalDate()
            hora = fh.toLocalTime()
            cargado = true
        }
    }

    fun salir() {
        if (cambios) confirmarSalida = true else onBack()
    }
    BackHandler(enabled = cambios) { confirmarSalida = true }

    // Vista previa de la cita para validar empalmes
    val fechaSel = fecha
    val horaSel = hora
    val inicio = if (fechaSel != null && horaSel != null) LocalDateTime.of(fechaSel, horaSel).aMillis() else null
    val borrador = inicio?.let { Cita(id = id.orEmpty(), fechaHora = it, duracionMin = duracion) }
    val empalmes = borrador?.let { b -> citas.filter { it.activa && it.seEmpalmaCon(b) } }.orEmpty()
    val enElPasado = inicio != null && inicio < System.currentTimeMillis() && esNueva

    val sugerencias = if (paciente.length >= 2) pacientes.filter {
        it.nombre.claveNombre().contains(paciente.claveNombre()) && it.nombre.claveNombre() != paciente.claveNombre()
    }.take(4) else emptyList()

    val ocupadas = fecha?.let { f ->
        citas.filter { it.activa && it.id != id && it.fechaHora.aFechaHora().toLocalDate() == f }
    }.orEmpty()
    val libres = fecha?.let { f ->
        val ahora = LocalDateTime.now()
        HORARIO.filter { h ->
            val ini = LocalDateTime.of(f, h)
            val tmp = Cita(fechaHora = ini.aMillis(), duracionMin = duracion)
            ini.isAfter(ahora) && ocupadas.none { it.seEmpalmaCon(tmp) }
        }
    }.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BarraSuperior(if (esNueva) "Nueva cita" else "Editar cita", onBack = { salir() }) {
                if (!esNueva) {
                    IconButton(onClick = { confirmarEliminar = true }) { Icon(Icons.Rounded.Delete, "Eliminar") }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ---------- Paciente ----------
            Seccion("Paciente")
            OutlinedTextField(
                value = paciente,
                onValueChange = { paciente = it; cambios = true },
                label = { Text("Nombre del paciente") },
                leadingIcon = { Icon(Icons.Rounded.Person, null) },
                singleLine = true,
                isError = intento && paciente.isBlank(),
                supportingText = if (intento && paciente.isBlank()) ({ Text("Campo obligatorio") }) else null,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            AnimatedVisibility(sugerencias.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sugerencias.forEach { p ->
                        SuggestionChip(
                            onClick = {
                                paciente = p.nombre
                                if (p.telefono.isNotBlank()) telefono = p.telefono
                                cambios = true
                            },
                            icon = { Avatar(p.nombre, tamano = 20.dp) },
                            label = { Text("${p.nombre} · ${p.total} citas") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = telefono,
                onValueChange = { v -> telefono = v.filter { it.isDigit() || it in "+ -()" }.take(20); cambios = true },
                label = { Text("Teléfono (para llamar o WhatsApp)") },
                leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )

            // ---------- Motivo ----------
            Seccion("Motivo de la consulta")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MOTIVOS.forEach { m ->
                    FilterChip(selected = motivo == m, onClick = { motivo = m; cambios = true }, label = { Text(m) })
                }
            }

            // ---------- Fecha y hora ----------
            Seccion("Fecha y hora")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val hoy = LocalDate.now()
                listOf("Hoy" to hoy, "Mañana" to hoy.plusDays(1), "En 1 semana" to hoy.plusWeeks(1)).forEach { (t, d) ->
                    FilterChip(selected = fecha == d, onClick = { fecha = d; cambios = true }, label = { Text(t) })
                }
            }
            CampoSeleccion(
                icono = Icons.Rounded.CalendarMonth,
                texto = fecha?.formatoLargo() ?: "Selecciona la fecha",
                vacio = fecha == null,
                conError = intento && fecha == null,
                onClick = { mostrarFecha = true }
            )
            CampoSeleccion(
                icono = Icons.Rounded.Schedule,
                texto = hora?.formato() ?: "Selecciona la hora",
                vacio = hora == null,
                conError = intento && hora == null,
                onClick = { mostrarHora = true }
            )
            if (fecha != null) {
                Text(
                    if (libres.isEmpty()) "No hay espacios libres en el horario de 9:00 a 19:00"
                    else "Espacios libres (toca para elegir):",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    libres.forEach { h ->
                        FilterChip(selected = hora == h, onClick = { hora = h; cambios = true }, label = { Text(h.formato()) })
                    }
                }
            }

            Seccion("Duración")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DURACIONES.forEach { d ->
                    FilterChip(selected = duracion == d, onClick = { duracion = d; cambios = true }, label = { Text(minutosATexto(d)) })
                }
            }

            // Avisos
            AnimatedVisibility(empalmes.isNotEmpty()) {
                Aviso(
                    "Se empalma con " + empalmes.joinToString { "${it.paciente} (${it.fechaHora.aFechaHora().toLocalTime().formato()})" } +
                            ". Puedes guardarla de todos modos."
                )
            }
            AnimatedVisibility(enElPasado) {
                Aviso("La fecha y hora elegidas ya pasaron.", Icons.Rounded.History)
            }

            // ---------- Extras ----------
            Seccion("Detalles")
            OutlinedTextField(
                value = costo,
                onValueChange = { v ->
                    val limpio = v.replace(',', '.').filter { it.isDigit() || it == '.' }
                    if (limpio.count { it == '.' } <= 1) { costo = limpio.take(10); cambios = true }
                },
                label = { Text("Costo estimado (opcional)") },
                leadingIcon = { Icon(Icons.Rounded.AttachMoney, null) },
                suffix = { Text("MXN") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notas,
                onValueChange = { notas = it; cambios = true },
                label = { Text("Notas (alergias, tratamiento, etc.)") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, null) },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Alérgico a penicilina", "Primera visita", "Requiere radiografía", "Control").forEach { n ->
                    AssistChip(
                        onClick = { notas = if (notas.isBlank()) n else "$notas\n$n"; cambios = true },
                        label = { Text("+ $n") }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    intento = true
                    val f = fecha
                    val h = hora
                    if (paciente.isNotBlank() && f != null && h != null) {
                        val base = existente ?: Cita()
                        vm.guardar(
                            base.copy(
                                paciente = paciente.trim(),
                                telefono = telefono.trim(),
                                motivo = motivo,
                                fechaHora = LocalDateTime.of(f, h).aMillis(),
                                duracionMin = duracion,
                                costo = costo.toDoubleOrNull() ?: 0.0,
                                notas = notas.trim(),
                                // Si se reprograma una cita cancelada, vuelve a quedar pendiente
                                estado = if (base.estado == EstadoCita.CANCELADA && esNueva.not() &&
                                    base.fechaHora != LocalDateTime.of(f, h).aMillis()
                                ) EstadoCita.PENDIENTE else base.estado
                            ),
                            mensaje = if (esNueva) "Cita agendada para ${paciente.trim()}" else "Cambios guardados"
                        )
                        onBack()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .navigationBarsPadding(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(if (esNueva) "Agendar cita" else "Guardar cambios", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    // ---------- Diálogos ----------

    if (mostrarFecha) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (fecha ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarFecha = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        fecha = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate(); cambios = true
                    }
                    mostrarFecha = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { mostrarFecha = false }) { Text("Cancelar") } }
        ) { DatePicker(state = state) }
    }

    if (mostrarHora) {
        val state = rememberTimePickerState(initialHour = hora?.hour ?: 9, initialMinute = hora?.minute ?: 0, is24Hour = false)
        AlertDialog(
            onDismissRequest = { mostrarHora = false },
            title = { Text("Selecciona la hora") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    hora = LocalTime.of(state.hour, state.minute); cambios = true
                    mostrarHora = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { mostrarHora = false }) { Text("Cancelar") } }
        )
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Descartar cambios?") },
            text = { Text("Tienes cambios sin guardar en esta cita.") },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; onBack() }) { Text("Descartar") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Seguir editando") } }
        )
    }

    if (confirmarEliminar && existente != null) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar cita") },
            text = { Text("¿Eliminar la cita de ${existente.paciente}? Podrás deshacerlo unos segundos.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    vm.eliminar(existente)
                    onBack()
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Seccion(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Aviso(texto: String, icono: ImageVector = Icons.Rounded.WarningAmber) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Amber.copy(alpha = 0.18f))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, null, tint = Amber)
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CampoSeleccion(icono: ImageVector, texto: String, vacio: Boolean, conError: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (conError) 2.dp else 1.dp,
            color = if (conError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(texto, color = if (vacio) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        }
    }
}
