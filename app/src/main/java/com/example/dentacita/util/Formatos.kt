package com.example.dentacita.util

import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val LOCALE_MX: Locale = Locale.forLanguageTag("es-MX")

private val fmtLargo = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", LOCALE_MX)
private val fmtTitulo = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", LOCALE_MX)
private val fmtCorta = DateTimeFormatter.ofPattern("EEE d MMM", LOCALE_MX)
private val fmtHora = DateTimeFormatter.ofPattern("h:mm a", LOCALE_MX)
private val fmtHoraCorta = DateTimeFormatter.ofPattern("h:mm", LOCALE_MX)
private val fmtAmPm = DateTimeFormatter.ofPattern("a", LOCALE_MX)

fun Long.aFechaHora(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

fun Long.aFecha(): LocalDate = aFechaHora().toLocalDate()

fun LocalDateTime.aMillis(): Long =
    atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun String.capitalizar() = replaceFirstChar { it.uppercase() }

fun LocalDate.formatoLargo(): String = format(fmtLargo).capitalizar()
fun LocalDate.tituloDia(): String = format(fmtTitulo).capitalizar()
fun LocalDate.diaSemanaCorto(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, LOCALE_MX).replace(".", "").uppercase()

fun LocalDateTime.fechaCorta(): String = format(fmtCorta).replace(".", "").capitalizar()
fun LocalDateTime.horaCorta(): String = format(fmtHoraCorta)
fun LocalDateTime.amPm(): String = format(fmtAmPm)
fun LocalTime.formato(): String = format(fmtHora)

/** "Hoy", "Mañana", "Ayer" o la fecha completa. */
fun LocalDate.relativa(hoy: LocalDate = LocalDate.now()): String = when (this) {
    hoy -> "Hoy · ${tituloDia()}"
    hoy.plusDays(1) -> "Mañana · ${tituloDia()}"
    hoy.minusDays(1) -> "Ayer · ${tituloDia()}"
    else -> tituloDia()
}

fun saludo(hora: Int = LocalTime.now().hour): String = when {
    hora < 12 -> "Buenos días"
    hora < 19 -> "Buenas tardes"
    else -> "Buenas noches"
}

fun cuentaRegresiva(destino: LocalDateTime, ahora: LocalDateTime = LocalDateTime.now()): String {
    val min = Duration.between(ahora, destino).toMinutes()
    return when {
        min < 0 -> "En curso"
        min < 1 -> "Es ahora"
        min < 60 -> "En $min min"
        min < 60 * 24 -> "En ${min / 60} h ${min % 60} min"
        else -> {
            val d = min / (60 * 24)
            if (d == 1L) "En 1 día" else "En $d días"
        }
    }
}

fun minutosATexto(min: Int): String = when {
    min < 60 -> "$min min"
    min % 1440 == 0 -> if (min == 1440) "1 día" else "${min / 1440} días"
    min % 60 == 0 -> "${min / 60} h"
    else -> "${min / 60} h ${min % 60} min"
}

private val fmtMoneda: NumberFormat = NumberFormat.getCurrencyInstance(LOCALE_MX)
fun Double.moneda(): String = fmtMoneda.format(this)

fun inicialesDe(nombre: String): String {
    val partes = nombre.trim().split(" ").filter { it.isNotBlank() }
    return when {
        partes.isEmpty() -> "?"
        partes.size == 1 -> partes[0].take(1).uppercase()
        else -> (partes[0].take(1) + partes[1].take(1)).uppercase()
    }
}

/** Deja solo dígitos y '+' para usar en tel: / wa.me */
fun limpiarTelefono(tel: String): String = tel.filter { it.isDigit() || it == '+' }

/** Para WhatsApp: si el número es de 10 dígitos (México) se antepone 52. */
fun telefonoWhatsApp(tel: String): String {
    val digitos = limpiarTelefono(tel).removePrefix("+")
    return if (digitos.length == 10) "52$digitos" else digitos
}
