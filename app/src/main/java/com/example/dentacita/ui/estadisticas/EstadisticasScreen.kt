package com.example.dentacita.ui.estadisticas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.ui.citas.CitasViewModel
import com.example.dentacita.ui.componentes.EncabezadoGradiente
import com.example.dentacita.ui.componentes.EstadoVacio
import com.example.dentacita.ui.componentes.StatGlass
import com.example.dentacita.ui.componentes.TituloEncabezado
import com.example.dentacita.ui.componentes.coloresEstado
import com.example.dentacita.ui.theme.PaletaGraficas
import com.example.dentacita.util.aFecha
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.moneda
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import com.example.dentacita.util.LOCALE_MX
import com.example.dentacita.util.formato

private enum class Periodo(val etiqueta: String) { SEMANA("Semana"), MES("Mes"), ANIO("Año"), TODO("Todo") }

private fun Periodo.rango(hoy: LocalDate): Pair<LocalDate, LocalDate>? = when (this) {
    Periodo.SEMANA -> hoy.with(DayOfWeek.MONDAY).let { it to it.plusDays(6) }
    Periodo.MES -> hoy.withDayOfMonth(1).let { it to it.plusMonths(1).minusDays(1) }
    Periodo.ANIO -> hoy.withDayOfYear(1).let { it to it.plusYears(1).minusDays(1) }
    Periodo.TODO -> null
}

@Composable
fun EstadisticasScreen(vm: CitasViewModel) {
    val agenda by vm.agenda.collectAsState()
    var periodo by rememberSaveable { mutableStateOf(Periodo.MES) }
    val hoy = LocalDate.now()
    val rango = periodo.rango(hoy)
    val citas = agenda.lista.filter { c ->
        rango == null || c.fechaHora.aFecha().let { !it.isBefore(rango.first) && !it.isAfter(rango.second) }
    }

    val completadas = citas.filter { it.estado == EstadoCita.COMPLETADA }
    val canceladas = citas.count { it.estado == EstadoCita.CANCELADA }
    val cerradas = completadas.size + canceladas
    val asistencia = if (cerradas == 0) 0 else completadas.size * 100 / cerradas
    val ingresos = completadas.sumOf { it.costo }
    val porCobrar = citas.filter { it.activa }.sumOf { it.costo }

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
                TituloEncabezado("Estadísticas", "Así va tu consultorio")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatGlass("Citas", "${citas.size}", Modifier.weight(1f))
                    StatGlass("Asistencia", "$asistencia%", Modifier.weight(1f))
                    StatGlass("Ingresos", ingresos.moneda(), Modifier.weight(1.4f))
                }
            }

            SingleChoiceSegmentedButtonRow(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Periodo.entries.forEachIndexed { i, p ->
                    SegmentedButton(
                        selected = periodo == p,
                        onClick = { periodo = p },
                        shape = SegmentedButtonDefaults.itemShape(i, Periodo.entries.size),
                        label = { Text(p.etiqueta) }
                    )
                }
            }

            if (citas.isEmpty()) {
                EstadoVacio(Icons.Rounded.Insights, "Sin datos en este periodo", "Agenda y completa citas para ver tus estadísticas")
                return@Column
            }

            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi(Icons.Rounded.CheckCircle, "Completadas", "${completadas.size}", Modifier.weight(1f))
                Kpi(Icons.Rounded.AttachMoney, "Por cobrar", porCobrar.moneda(), Modifier.weight(1f))
            }
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi(
                    Icons.Rounded.AttachMoney, "Ticket promedio",
                    if (completadas.isEmpty()) "—" else (ingresos / completadas.size).moneda(), Modifier.weight(1f)
                )
                val horaPico = citas.groupingBy { it.fechaHora.aFechaHora().hour }.eachCount().maxByOrNull { it.value }?.key
                Kpi(Icons.Rounded.Schedule, "Hora más ocupada", horaPico?.let { LocalTime.of(it, 0).formato() } ?: "—", Modifier.weight(1f))
            }

            Tarjeta("Citas por día de la semana", "Toca una barra para ver el detalle") {
                val conteo = DayOfWeek.entries.map { d -> citas.count { it.fechaHora.aFechaHora().dayOfWeek == d } }
                GraficaBarras(
                    valores = conteo,
                    etiquetas = DayOfWeek.entries.map { it.getDisplayName(TextStyle.NARROW, LOCALE_MX).uppercase() },
                    detalle = { i -> "${DayOfWeek.entries[i].getDisplayName(TextStyle.FULL, LOCALE_MX)}: ${conteo[i]} citas" },
                    clave = periodo
                )
            }

            Tarjeta("Estado de las citas") {
                Dona(citas, periodo)
            }

            Tarjeta("Tratamientos más solicitados") {
                val porMotivo = citas.groupingBy { it.motivo }.eachCount().entries.sortedByDescending { it.value }
                val max = porMotivo.maxOf { it.value }.toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    porMotivo.forEachIndexed { i, (motivo, n) ->
                        BarraHorizontal(motivo, n, n / max, PaletaGraficas[i % PaletaGraficas.size], periodo)
                    }
                }
            }

            if (periodo == Periodo.ANIO || periodo == Periodo.TODO) {
                Tarjeta("Ingresos por mes (últimos 6)") {
                    val meses = (5 downTo 0).map { hoy.minusMonths(it.toLong()).withDayOfMonth(1) }
                    val valores = meses.map { m ->
                        agenda.lista.filter {
                            it.estado == EstadoCita.COMPLETADA &&
                                    it.fechaHora.aFecha().let { f -> f.year == m.year && f.month == m.month }
                        }.sumOf { it.costo }
                    }
                    GraficaBarras(
                        valores = valores.map { it.toInt() },
                        etiquetas = meses.map { it.month.getDisplayName(TextStyle.SHORT, LOCALE_MX).replace(".", "") },
                        detalle = { i ->
                            "${meses[i].month.getDisplayName(TextStyle.FULL, LOCALE_MX)} ${meses[i].year}: ${valores[i].moneda()}"
                        },
                        clave = periodo
                    )
                }
            }
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, subtitulo: String? = null, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (subtitulo != null) {
                    Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            contenido()
        }
    }
}

@Composable
private fun Kpi(icono: ImageVector, etiqueta: String, valor: String, modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) { Icon(icono, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
        Column {
            Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** Gráfica de barras verticales animada; tocar una barra la resalta y muestra su valor. */
@Composable
private fun GraficaBarras(valores: List<Int>, etiquetas: List<String>, detalle: (Int) -> String, clave: Any) {
    var seleccion by remember(clave) { mutableStateOf<Int?>(null) }
    val anim = remember(clave) { Animatable(0f) }
    LaunchedEffect(clave) { anim.animateTo(1f, tween(700)) }
    val max = (valores.maxOrNull() ?: 0).coerceAtLeast(1)
    val primario = MaterialTheme.colorScheme.primary
    val tenue = MaterialTheme.colorScheme.primaryContainer
    val guia = MaterialTheme.colorScheme.outlineVariant

    Text(
        seleccion?.let(detalle) ?: "Máximo: $max",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .pointerInput(valores) {
                detectTapGestures { pos ->
                    val ancho = size.width / valores.size
                    val i = (pos.x / ancho).toInt().coerceIn(0, valores.lastIndex)
                    seleccion = if (seleccion == i) null else i
                }
            }
    ) {
        val ancho = size.width / valores.size
        val barra = ancho * 0.55f
        for (k in 1..3) {
            val y = size.height * k / 4f
            drawLine(guia, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        valores.forEachIndexed { i, v ->
            val alto = (v / max.toFloat()) * size.height * anim.value
            val x = i * ancho + (ancho - barra) / 2
            drawRoundRect(
                color = if (seleccion == null || seleccion == i) primario else tenue,
                topLeft = Offset(x, size.height - alto),
                size = Size(barra, alto.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
    Row(Modifier.fillMaxWidth()) {
        etiquetas.forEachIndexed { i, e ->
            Text(
                e,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (seleccion == i) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Dona(citas: List<Cita>, clave: Any) {
    val datos = EstadoCita.entries.map { e -> e to citas.count { it.estado == e } }.filter { it.second > 0 }
    val total = datos.sumOf { it.second }.toFloat()
    val colores = datos.map { coloresEstado(it.first).acento }
    val anim = remember(clave) { Animatable(0f) }
    LaunchedEffect(clave) { anim.animateTo(1f, tween(900)) }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val grosor = 22.dp.toPx()
                var inicio = -90f
                datos.forEachIndexed { i, (_, n) ->
                    val barrido = 360f * (n / total) * anim.value
                    drawArc(
                        color = colores[i],
                        startAngle = inicio,
                        sweepAngle = (barrido - 2f).coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = Offset(grosor / 2, grosor / 2),
                        size = Size(size.width - grosor, size.height - grosor),
                        style = Stroke(grosor)
                    )
                    inicio += barrido
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${total.toInt()}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("citas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            datos.forEachIndexed { i, (e, n) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(colores[i]))
                    Text("${e.etiqueta}: $n (${(n * 100 / total).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun BarraHorizontal(etiqueta: String, valor: Int, fraccion: Float, color: Color, clave: Any) {
    val anim = remember(clave, etiqueta) { Animatable(0f) }
    LaunchedEffect(clave, fraccion) { anim.animateTo(fraccion, tween(700)) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("$valor", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(anim.value.coerceIn(0.02f, 1f))
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

