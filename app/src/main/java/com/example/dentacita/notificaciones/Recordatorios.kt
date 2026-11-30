package com.example.dentacita.notificaciones

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.dentacita.MainActivity
import com.example.dentacita.R
import com.example.dentacita.contenedor
import com.example.dentacita.data.model.Cita
import com.example.dentacita.util.aFechaHora
import com.example.dentacita.util.formato
import com.example.dentacita.util.minutosATexto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

const val CANAL_RECORDATORIOS = "recordatorios_citas"
const val EXTRA_CITA_ID = "citaId"

fun crearCanalNotificaciones(context: Context) {
    val canal = NotificationChannel(
        CANAL_RECORDATORIOS,
        "Recordatorios de citas",
        NotificationManager.IMPORTANCE_HIGH
    ).apply { description = "Avisos antes de cada consulta odontológica" }
    context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
}

private fun pendingAlarma(context: Context, citaId: String, cita: Cita? = null, minutos: Int = 0): PendingIntent {
    val intent = Intent(context, RecordatorioReceiver::class.java).apply {
        action = "com.example.dentacita.RECORDATORIO"
        putExtra(EXTRA_CITA_ID, citaId)
        if (cita != null) {
            putExtra("paciente", cita.paciente)
            putExtra("motivo", cita.motivo)
            putExtra("fechaHora", cita.fechaHora)
            putExtra("minutos", minutos)
        }
    }
    return PendingIntent.getBroadcast(
        context, citaId.hashCode(), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/**
 * Deja programadas exactamente las alarmas de las citas activas futuras y cancela
 * las que ya no aplican (citas borradas, completadas, canceladas o pasadas).
 */
fun sincronizarRecordatorios(context: Context, citas: List<Cita>) {
    val prefs = context.contenedor.preferencias
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    val ahora = System.currentTimeMillis()
    val minutos = prefs.minutosAntes.value

    val aProgramar = if (!prefs.recordatoriosActivos.value) emptyList()
    else citas.filter { it.activa && it.fechaHora > ahora }

    val nuevos = aProgramar.map { it.id }.toSet()
    (prefs.alarmasProgramadas - nuevos).forEach { id ->
        alarmManager.cancel(pendingAlarma(context, id))
    }

    aProgramar.forEach { cita ->
        // Si ya pasó el momento del aviso, se avisa en unos segundos
        val disparo = maxOf(cita.fechaHora - minutos * 60_000L, ahora + 10_000L)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, disparo, pendingAlarma(context, cita.id, cita, minutos)
        )
    }
    prefs.alarmasProgramadas = nuevos
}

fun cancelarTodosLosRecordatorios(context: Context) = sincronizarRecordatorios(context, emptyList())

fun notificacionesPermitidas(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

fun mostrarNotificacion(context: Context, citaId: String, titulo: String, texto: String) {
    if (!notificacionesPermitidas(context)) return
    val abrir = PendingIntent.getActivity(
        context, citaId.hashCode(),
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CITA_ID, citaId)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notificacion = NotificationCompat.Builder(context, CANAL_RECORDATORIOS)
        .setSmallIcon(R.drawable.ic_notificacion)
        .setColor(0xFF00707F.toInt())
        .setContentTitle(titulo)
        .setContentText(texto)
        .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setContentIntent(abrir)
        .setAutoCancel(true)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(citaId.hashCode(), notificacion)
    } catch (_: SecurityException) {
        // El usuario revocó el permiso justo ahora: no hay nada que hacer.
    }
}

class RecordatorioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_CITA_ID) ?: return
        val paciente = intent.getStringExtra("paciente") ?: "Paciente"
        val motivo = intent.getStringExtra("motivo") ?: "Consulta"
        val fechaHora = intent.getLongExtra("fechaHora", 0L)
        val minutos = intent.getIntExtra("minutos", 60)
        val hora = if (fechaHora > 0) fechaHora.aFechaHora().toLocalTime().formato() else ""

        mostrarNotificacion(
            context, id,
            titulo = "Cita próxima: $paciente",
            texto = "$motivo a las $hora (aviso ${minutosATexto(minutos)} antes)"
        )
        // Ya disparó: se quita de la lista de alarmas pendientes
        val prefs = context.contenedor.preferencias
        prefs.alarmasProgramadas = prefs.alarmasProgramadas - id
    }
}

/** Las alarmas se borran al apagar el teléfono: aquí se vuelven a programar. */
class ArranqueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val contenedor = context.contenedor
        val uid = contenedor.authRepo.usuarioActual?.uid ?: return

        val pendiente = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val citas = contenedor.citasRepo.obtenerTodas(uid)
                // Solo se olvidan los ids previos: las alarmas ya no existen tras reiniciar
                contenedor.preferencias.alarmasProgramadas = emptySet()
                sincronizarRecordatorios(context, citas)
            } catch (_: Exception) {
            } finally {
                pendiente.finish()
            }
        }
    }
}
