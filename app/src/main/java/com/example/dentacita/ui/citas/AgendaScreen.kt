package com.example.dentacita.ui.citas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.ui.componentes.Contador
import com.example.dentacita.ui.componentes.EncabezadoGradiente
import com.example.dentacita.ui.componentes.EstadoVacio
import com.example.dentacita.ui.componentes.StatGlass
import com.example.dentacita.ui.componentes.TituloEncabezado
import com.example.dentacita.ui.theme.BrandGradient
import com.example.dentacita.ui.theme.Mint
import com.example.dentacita.ui.theme.Teal
import com.example.dentacita.util.aFecha
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.cuentaRegresiva
import com.example.dentacita.util.diaSemanaCorto
import com.example.dentacita.util.fechaCorta
import com.example.dentacita.util.formato
import com.example.dentacita.util.relativa
import com.example.dentacita.util.saludo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

private enum class Filtro(val etiqueta: String, val estado: EstadoCita?) {
    TODAS("Todas", null),
    PENDIENTES("Pendientes", EstadoCita.PENDIENTE),
    CONFIRMADAS("Confirmadas", EstadoCita.CONFIRMADA),
    COMPLETADAS("Completadas", EstadoCita.COMPLETADA),
    CANCELADAS("Canceladas", EstadoCita.CANCELADA)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AgendaScreen(
    vm: CitasViewModel,
    onNueva: (LocalDate?) -> Unit,
    onAbrir: (String) -> Unit,
    onEditar: (String) -> Unit
) {
    val agenda by vm.agenda.collectAsState()
    val nombre by vm.nombreUsuario.collectAsState()
    val perfil by vm.perfil.collectAsState()
    val consultorio = perfil?.consultorio.orEmpty()

    var filtro by rememberSaveable { mutableStateOf(Filtro.TODAS) }
    var diaSel by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var verAnteriores by rememberSaveable { mutableStateOf(false) }

    // Reloj que se actualiza cada 30 s para la cuenta regresiva
    val ahora by produceState(LocalDateTime.now()) {
        while (true) {
            delay(30_000); value = LocalDateTime.now()
        }
    }
    val hoy = ahora.toLocalDate()
    val dias = remember(hoy) { (-3..20).map { hoy.plusDays(it.toLong()) } }

    val citas = agenda.lista
    val activas = citas.filter { it.activa }
    val citasHoy = activas.count { it.fechaHora.aFecha() == hoy }
    val proxima = activas.filter { it.fin > System.currentTimeMillis() }.minByOrNull { it.fechaHora }
    val diasConCitas = activas.map { it.fechaHora.aFecha() }.toSet()

    val lunes = hoy.with(DayOfWeek.MONDAY)
    val semana = citas.filter { it.fechaHora.aFecha().let { f -> !f.isBefore(lunes) && f.isBefore(lunes.plusDays(7)) } }
    val completadasSemana = semana.count { it.estado == EstadoCita.COMPLETADA }
    val semanaValidas = semana.count { it.estado != EstadoCita.CANCELADA }

    val texto = busqueda.trim().lowercase()
    val lista = citas
        .filter { filtro.estado == null || it.estado == filtro.estado }
        .filter { diaSel == null || it.fechaHora.aFecha() == diaSel }
        .filter { diaSel != null || texto.isNotEmpty() || verAnteriores || !it.fechaHora.aFecha().isBefore(hoy) }
        .filter {
            texto.isEmpty() || it.paciente.lowercase().contains(texto) ||
                    it.motivo.lowercase().contains(texto) || it.telefono.contains(texto)
        }
        .let { if (verAnteriores && diaSel == null) it.sortedByDescending { c -> c.fechaHora } else it }
    val agrupadas = lista.groupBy { it.fechaHora.aFecha() }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val fabExpandido by remember { derivedStateOf { listState.firstVisibleItemIndex < 2 } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNueva(diaSel) },
                expanded = fabExpandido,
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Nueva cita") },
                text = { Text("Nueva cita") },
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Hero(
                    nombre = nombre,
                    hora = ahora.hour,
                    citasHoy = citasHoy,
                    pendientes = activas.count { it.fechaHora.aFecha() >= hoy },
                    semana = semana.size,
                    completadasSemana = completadasSemana,
                    totalSemana = semanaValidas,
                    proxima = proxima,
                    ahora = ahora,
                    onHoy = {
                        diaSel = hoy
                        scope.launch { listState.animateScrollToItem(1) }
                    },
                    onAbrirProxima = { proxima?.let { onAbrir(it.id) } }
                )
            }

            item {
                BarraBusqueda(busqueda, { busqueda = it }, Modifier.padding(horizontal = 20.dp))
            }

            item {
                TiraDias(dias = dias, hoy = hoy, seleccionado = diaSel, conCitas = diasConCitas, onSelect = { diaSel = it })
            }

            item {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Filtro.entries.forEach { f ->
                        val n = if (f.estado == null) citas.size else citas.count { it.estado == f.estado }
                        FilterChip(
                            selected = filtro == f,
                            onClick = { filtro = f },
                            label = { Text("${f.etiqueta} · $n") }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            texto.isNotEmpty() -> "Resultados"
                            diaSel != null -> diaSel!!.relativa(hoy)
                            verAnteriores -> "Historial completo"
                            else -> "Próximas citas"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (diaSel == null && texto.isEmpty()) {
                        FilterChip(
                            selected = verAnteriores,
                            onClick = { verAnteriores = !verAnteriores },
                            label = { Text("Anteriores") },
                            leadingIcon = { Icon(Icons.Rounded.History, null, Modifier.size(FilterChipDefaults.IconSize)) }
                        )
                        Box(Modifier.width(8.dp))
                    }
                    Contador(lista.size)
                }
            }

            when {
                agenda.cargando -> item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                agenda.error != null -> item {
                    EstadoVacio(Icons.Rounded.CloudOff, "No pudimos cargar tus citas", agenda.error!!)
                }
                lista.isEmpty() -> item {
                    if (texto.isNotEmpty()) {
                        EstadoVacio(Icons.Rounded.SearchOff, "Sin resultados", "No hay citas que coincidan con “$busqueda”")
                    } else {
                        EstadoVacio(
                            Icons.Rounded.EventAvailable,
                            "No hay citas aquí",
                            "Cambia el filtro o agenda una nueva",
                            accion = {
                                FilledTonalButton(onClick = { onNueva(diaSel) }) {
                                    Icon(Icons.Rounded.Add, null); Box(Modifier.width(6.dp)); Text("Agendar cita")
                                }
                            }
                        )
                    }
                }
            }

            agrupadas.forEach { (fecha, delDia) ->
                if (diaSel == null) {
                    stickyHeader(key = "h_$fecha") {
                        Text(
                            fecha.relativa(hoy),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (fecha == hoy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 24.dp, vertical = 6.dp)
                        )
                    }
                }
                items(delDia, key = { it.id }) { cita ->
                    TarjetaCitaDeslizable(
                        cita = cita,
                        consultorio = consultorio,
                        mostrarFecha = false,
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 20.dp),
                        onAbrir = { onAbrir(cita.id) },
                        onEditar = { onEditar(cita.id) },
                        onEstado = { vm.cambiarEstado(cita, it) },
                        onEliminar = { vm.eliminar(cita) }
                    )
                }
            }
        }
    }
}

// ---------- Encabezado ----------

@Composable
private fun Hero(
    nombre: String,
    hora: Int,
    citasHoy: Int,
    pendientes: Int,
    semana: Int,
    completadasSemana: Int,
    totalSemana: Int,
    proxima: Cita?,
    ahora: LocalDateTime,
    onHoy: () -> Unit,
    onAbrirProxima: () -> Unit
) {
    EncabezadoGradiente {
        TituloEncabezado(
            titulo = if (nombre.isBlank()) "Tu agenda dental" else nombre,
            subtitulo = saludo(hora) + ","
        ) {
            IconButton(
                onClick = onHoy,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(Icons.Rounded.Today, contentDescription = "Ver hoy", tint = Color.White)
            }
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("$citasHoy", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(
                if (citasHoy == 1) "cita\npara hoy" else "citas\npara hoy",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatGlass("Por atender", "$pendientes", Modifier.weight(1f))
            StatGlass("Esta semana", "$semana", Modifier.weight(1f))
            StatGlass("Hechas", "$completadasSemana", Modifier.weight(1f))
        }

        ProgresoSemanal(
            progreso = if (totalSemana == 0) 0f else completadasSemana / totalSemana.toFloat(),
            completadas = completadasSemana,
            total = totalSemana
        )

        ProximaCita(proxima, ahora, onAbrirProxima)
    }
}

@Composable
private fun ProgresoSemanal(progreso: Float, completadas: Int, total: Int) {
    val animado by animateFloatAsState(progreso, label = "progreso")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val grosor = 6.dp.toPx()
                drawArc(Color.White.copy(alpha = 0.25f), -90f, 360f, false, style = Stroke(grosor, cap = StrokeCap.Round))
                drawArc(Mint, -90f, 360f * animado, false, style = Stroke(grosor, cap = StrokeCap.Round))
            }
            Text("${(progreso * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Column {
            Text("Avance de la semana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
            Text(
                if (total == 0) "Aún no hay citas esta semana" else "$completadas de $total consultas completadas",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun ProximaCita(cita: Cita?, ahora: LocalDateTime, onClick: () -> Unit) {
    val fh = cita?.fechaHora?.aFechaHora()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
            .clickable(enabled = cita != null, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Teal)
        }
        Column(modifier = Modifier.weight(1f)) {
            if (cita != null && fh != null) {
                Text(
                    "Próxima: ${cita.paciente}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${cita.motivo} · ${fh.fechaCorta()}, ${fh.toLocalTime().formato()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(cuentaRegresiva(fh, ahora), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Mint)
            } else {
                Text("Sin citas próximas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Agenda una con el botón “Nueva cita”", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

// ---------- Búsqueda ----------

@Composable
private fun BarraBusqueda(valor: String, onCambio: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        placeholder = { Text("Buscar paciente, motivo o teléfono") },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = {
            AnimatedVisibility(valor.isNotEmpty()) {
                IconButton(onClick = { onCambio("") }) { Icon(Icons.Rounded.Close, "Limpiar") }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    )
}

// ---------- Tira de días ----------

@Composable
private fun TiraDias(
    dias: List<LocalDate>,
    hoy: LocalDate,
    seleccionado: LocalDate?,
    conCitas: Set<LocalDate>,
    onSelect: (LocalDate?) -> Unit
) {
    val estado = rememberLazyListState(initialFirstVisibleItemIndex = 3)
    LazyRow(
        state = estado,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            PildoraDia("TODOS", seleccionado == null, esHoy = false, punto = false, onClick = { onSelect(null) }) { color ->
                Icon(Icons.Rounded.CalendarMonth, null, tint = color, modifier = Modifier.size(24.dp))
            }
        }
        items(dias, key = { it.toEpochDay() }) { d ->
            PildoraDia(
                superior = if (d == hoy) "HOY" else d.diaSemanaCorto(),
                seleccionado = seleccionado == d,
                esHoy = d == hoy,
                punto = d in conCitas,
                atenuado = d.isBefore(hoy),
                onClick = { onSelect(if (seleccionado == d) null else d) }
            ) { color ->
                Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            }
        }
    }
}

@Composable
private fun PildoraDia(
    superior: String,
    seleccionado: Boolean,
    esHoy: Boolean,
    punto: Boolean,
    atenuado: Boolean = false,
    onClick: () -> Unit,
    centro: @Composable (Color) -> Unit
) {
    val forma = RoundedCornerShape(20.dp)
    val colorTexto = when {
        seleccionado -> Color.White
        atenuado -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val base = Modifier
        .width(58.dp)
        .clip(forma)
    Column(
        modifier = (if (seleccionado) base.background(BrandGradient)
        else base
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(
                if (esHoy) 2.dp else 1.dp,
                if (esHoy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                forma
            ))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(superior, style = MaterialTheme.typography.labelSmall, color = colorTexto.copy(alpha = 0.8f))
        centro(colorTexto)
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    if (punto) (if (seleccionado) Color.White else MaterialTheme.colorScheme.primary)
                    else Color.Transparent
                )
        )
    }
}

