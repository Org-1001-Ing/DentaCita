package com.example.dentacita.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import com.example.dentacita.data.model.Cita

private fun Context.lanzar(intent: Intent, error: String) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
    }
}

fun Context.llamar(telefono: String) =
    lanzar(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${limpiarTelefono(telefono)}")), "No hay app de teléfono")

fun Context.abrirWhatsApp(telefono: String, mensaje: String = "") {
    val uri = Uri.parse("https://wa.me/${telefonoWhatsApp(telefono)}?text=${Uri.encode(mensaje)}")
    lanzar(Intent(Intent.ACTION_VIEW, uri), "No se pudo abrir WhatsApp")
}

fun Context.compartirTexto(texto: String) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    lanzar(Intent.createChooser(envio, "Compartir cita"), "No hay apps para compartir")
}

fun Context.agregarACalendario(cita: Cita, consultorio: String) {
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "${cita.motivo} · ${cita.paciente}")
        putExtra(CalendarContract.Events.DESCRIPTION, cita.notas)
        putExtra(CalendarContract.Events.EVENT_LOCATION, consultorio)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cita.fechaHora)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, cita.fin)
    }
    lanzar(intent, "No hay app de calendario")
}

/** Mensaje listo para enviar al paciente por WhatsApp. */
fun mensajeRecordatorio(cita: Cita, consultorio: String): String {
    val fh = cita.fechaHora.aFechaHora()
    val lugar = consultorio.ifBlank { "el consultorio" }
    return "Hola ${cita.paciente.substringBefore(' ')}, te recordamos tu cita de ${cita.motivo.lowercase()} " +
            "en $lugar el ${fh.toLocalDate().tituloDia().lowercase()} a las ${fh.toLocalTime().formato()}. " +
            "¿Nos confirmas tu asistencia? 🦷"
}

fun textoCompartir(cita: Cita, consultorio: String): String {
    val fh = cita.fechaHora.aFechaHora()
    return buildString {
        appendLine("🦷 Cita dental${if (consultorio.isNotBlank()) " – $consultorio" else ""}")
        appendLine("Paciente: ${cita.paciente}")
        appendLine("Motivo: ${cita.motivo}")
        appendLine("Fecha: ${fh.toLocalDate().formatoLargo()}")
        appendLine("Hora: ${fh.toLocalTime().formato()} (${minutosATexto(cita.duracionMin)})")
        if (cita.notas.isNotBlank()) appendLine("Notas: ${cita.notas}")
    }.trim()
}
