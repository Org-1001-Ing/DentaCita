package com.example.dentacita.ui.pacientes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dentacita.data.model.Paciente
import com.example.dentacita.data.model.agruparPacientes
import com.example.dentacita.data.model.claveNombre
import com.example.dentacita.ui.citas.CitasViewModel
import com.example.dentacita.ui.citas.TarjetaCita
import com.example.dentacita.ui.componentes.Avatar
import com.example.dentacita.ui.componentes.BarraSuperior
import com.example.dentacita.ui.componentes.BotonContacto
import com.example.dentacita.ui.componentes.EncabezadoGradiente
import com.example.dentacita.ui.componentes.EstadoVacio
import com.example.dentacita.ui.componentes.StatGlass
import com.example.dentacita.ui.componentes.TituloEncabezado
import com.example.dentacita.ui.componentes.TituloSeccion
import com.example.dentacita.ui.theme.BrandGradient
import com.example.dentacita.ui.theme.Leaf
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.abrirWhatsApp
import com.example.dentacita.util.fechaCorta
import com.example.dentacita.util.llamar
import com.example.dentacita.util.moneda

private enum class Orden(val etiqueta: String) { NOMBRE("A–Z"), VISITAS("Más visitas"), RECIENTES("Recientes") }

@Composable
fun PacientesScreen(vm: CitasViewModel, onAbrirPaciente: (String) -> Unit) {
    val agenda by vm.agenda.collectAsState()
    val pacientes = remember(agenda.lista) { agenda.lista.agruparPacientes() }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var orden by rememberSaveable { mutableStateOf(Orden.NOMBRE) }
    val contexto = LocalContext.current
    val ahora = System.currentTimeMillis()

    val lista = pacientes
        .filter { busqueda.isBlank() || it.nombre.claveNombre().contains(busqueda.claveNombre()) || it.telefono.contains(busqueda.trim()) }
        .let { l ->
            when (orden) {
                Orden.NOMBRE -> l
                Orden.VISITAS -> l.sortedByDescending { it.total }
                Orden.RECIENTES -> l.sortedByDescending { p -> p.citas.maxOf { it.fechaHora } }
            }
        }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                EncabezadoGradiente {
                    TituloEncabezado("Pacientes", "Tu cartera de")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatGlass("Pacientes", "${pacientes.size}", Modifier.weight(1f))
                        StatGlass("Con cita próxima", "${pacientes.count { it.proxima(ahora) != null }}", Modifier.weight(1f))
                        StatGlass("Frecuentes", "${pacientes.count { it.completadas >= 3 }}", Modifier.weight(1f))
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar por nombre o teléfono") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (busqueda.isNotEmpty()) IconButton(onClick = { busqueda = "" }) { Icon(Icons.Rounded.Close, "Limpiar") }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
            item {
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Orden.entries.forEach { o ->
                        FilterChip(selected = orden == o, onClick = { orden = o }, label = { Text(o.etiqueta) })
                    }
                }
            }
            if (lista.isEmpty() && !agenda.cargando) {
                item {
                    EstadoVacio(
                        Icons.Rounded.Groups,
                        if (busqueda.isBlank()) "Aún no tienes pacientes" else "Sin resultados",
                        if (busqueda.isBlank()) "Se agregan solos al agendar su primera cita" else "Prueba con otro nombre"
                    )
                }
            }
            items(lista, key = { it.nombre.claveNombre() }) { p ->
                FilaPaciente(
                    p, ahora,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 20.dp),
                    onClick = { onAbrirPaciente(p.nombre) },
                    onLlamar = { contexto.llamar(p.telefono) },
                    onWhatsApp = { contexto.abrirWhatsApp(p.telefono, "Hola ${p.nombre.substringBefore(' ')}, ") }
                )
            }
        }
    }
}

@Composable
private fun FilaPaciente(
    p: Paciente,
    ahora: Long,
    modifier: Modifier,
    onClick: () -> Unit,
    onLlamar: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val proxima = p.proxima(ahora)
    val ultima = p.ultimaVisita(ahora)
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(p.nombre, tamano = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(p.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${p.total} ${if (p.total == 1) "cita" else "citas"}" +
                            (ultima?.let { " · última ${it.fechaHora.aFechaHora().fechaCorta()}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (proxima != null) {
                    Text(
                        "Próxima: ${proxima.fechaHora.aFechaHora().fechaCorta()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (p.telefono.isNotBlank()) {
                IconButton(onClick = onLlamar) { Icon(Icons.Rounded.Call, "Llamar", tint = MaterialTheme.colorScheme.primary) }
                IconButton(onClick = onWhatsApp) { Icon(Icons.AutoMirrored.Rounded.Chat, "WhatsApp", tint = Leaf) }
            }
        }
    }
}

// ---------- Historial de un paciente ----------

@Composable
fun HistorialPacienteScreen(
    vm: CitasViewModel,
    nombre: String,
    onBack: () -> Unit,
    onAbrirCita: (String) -> Unit,
    onEditarCita: (String) -> Unit,
    onNuevaCita: (String) -> Unit
) {
    val agenda by vm.agenda.collectAsState()
    val perfil by vm.perfil.collectAsState()
    val contexto = LocalContext.current
    val paciente = remember(agenda.lista, nombre) {
        agenda.lista.agruparPacientes().find { it.nombre.claveNombre() == nombre.claveNombre() }
    }
    val ahora = System.currentTimeMillis()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BarraSuperior("Historial", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNuevaCita(paciente?.nombre ?: nombre) },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Nueva cita") },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { padding ->
        if (paciente == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EstadoVacio(Icons.Rounded.Groups, "Paciente sin citas", "Agenda una cita para comenzar su historial")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(BrandGradient, RoundedCornerShape(28.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Avatar(paciente.nombre, tamano = 64.dp)
                        Column {
                            Text(paciente.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                            if (paciente.telefono.isNotBlank()) {
                                Text(paciente.telefono, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatGlass("Citas", "${paciente.total}", Modifier.weight(1f))
                        StatGlass("Atendidas", "${paciente.completadas}", Modifier.weight(1f))
                        StatGlass("Pagado", paciente.gastado.moneda(), Modifier.weight(1.3f))
                    }
                    if (paciente.telefono.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotonContacto(Icons.Rounded.Call, "Llamar", Color.White) { contexto.llamar(paciente.telefono) }
                            BotonContacto(Icons.AutoMirrored.Rounded.Chat, "WhatsApp", Color.White) {
                                contexto.abrirWhatsApp(paciente.telefono, "Hola ${paciente.nombre.substringBefore(' ')}, ")
                            }
                        }
                    }
                }
            }
            val proximas = paciente.citas.filter { it.activa && it.fin >= ahora }.sortedBy { it.fechaHora }
            val pasadas = paciente.citas - proximas.toSet()
            if (proximas.isNotEmpty()) {
                item { TituloSeccion("Próximas") }
                items(proximas, key = { it.id }) { c ->
                    TarjetaCita(
                        c, perfil?.consultorio.orEmpty(), mostrarFecha = true,
                        onAbrir = { onAbrirCita(c.id) }, onEditar = { onEditarCita(c.id) },
                        onEstado = { vm.cambiarEstado(c, it) }, onEliminar = { vm.eliminar(c) }
                    )
                }
            }
            if (pasadas.isNotEmpty()) {
                item { TituloSeccion("Historial") }
                items(pasadas, key = { it.id }) { c ->
                    TarjetaCita(
                        c, perfil?.consultorio.orEmpty(), mostrarFecha = true,
                        onAbrir = { onAbrirCita(c.id) }, onEditar = { onEditarCita(c.id) },
                        onEstado = { vm.cambiarEstado(c, it) }, onEliminar = { vm.eliminar(c) }
                    )
                }
            }
        }
    }
}
