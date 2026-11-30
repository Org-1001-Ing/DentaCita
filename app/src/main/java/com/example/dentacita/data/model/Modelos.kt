package com.example.dentacita.data.model

/** Estados posibles de una cita. `activa` = todavía va a ocurrir (recibe recordatorio). */
enum class EstadoCita(val etiqueta: String, val activa: Boolean) {
    PENDIENTE("Pendiente", true),
    CONFIRMADA("Confirmada", true),
    COMPLETADA("Completada", false),
    CANCELADA("Cancelada", false);

    companion object {
        fun desde(valor: String?): EstadoCita =
            entries.firstOrNull { it.name == valor } ?: PENDIENTE
    }
}

val MOTIVOS = listOf(
    "Revisión", "Limpieza", "Ortodoncia", "Extracción",
    "Endodoncia", "Blanqueamiento", "Resina", "Urgencia"
)

val DURACIONES = listOf(15, 30, 45, 60, 90, 120)

data class Cita(
    val id: String = "",
    val paciente: String = "",
    val telefono: String = "",
    val motivo: String = MOTIVOS.first(),
    /** Milisegundos desde 1970 (hora local del dispositivo al guardar). */
    val fechaHora: Long = 0L,
    val duracionMin: Int = 30,
    val costo: Double = 0.0,
    val notas: String = "",
    val estado: EstadoCita = EstadoCita.PENDIENTE,
    val creadaEn: Long = System.currentTimeMillis()
) {
    val activa: Boolean get() = estado.activa
    val fin: Long get() = fechaHora + duracionMin * 60_000L

    /** true si esta cita se empalma en horario con [otra]. */
    fun seEmpalmaCon(otra: Cita): Boolean =
        id != otra.id && fechaHora < otra.fin && otra.fechaHora < fin
}

/** Datos del consultorio/usuario guardados en Firestore (usuarios/{uid}). */
data class Perfil(
    val nombre: String = "",
    val consultorio: String = "",
    val correo: String = ""
)

/** Paciente derivado de las citas (se agrupa por nombre). */
data class Paciente(
    val nombre: String,
    val telefono: String,
    val citas: List<Cita>
) {
    val total: Int get() = citas.size
    val completadas: Int get() = citas.count { it.estado == EstadoCita.COMPLETADA }
    val gastado: Double get() = citas.filter { it.estado == EstadoCita.COMPLETADA }.sumOf { it.costo }
    fun ultimaVisita(ahora: Long): Cita? =
        citas.filter { it.estado == EstadoCita.COMPLETADA && it.fechaHora <= ahora }.maxByOrNull { it.fechaHora }
    fun proxima(ahora: Long): Cita? =
        citas.filter { it.activa && it.fechaHora >= ahora }.minByOrNull { it.fechaHora }
}

fun String.claveNombre(): String = trim().lowercase().replace(Regex("\\s+"), " ")

fun List<Cita>.agruparPacientes(): List<Paciente> =
    groupBy { it.paciente.claveNombre() }
        .map { (_, lista) ->
            val ordenadas = lista.sortedByDescending { it.fechaHora }
            Paciente(
                nombre = ordenadas.first().paciente.trim(),
                telefono = ordenadas.firstOrNull { it.telefono.isNotBlank() }?.telefono.orEmpty(),
                citas = ordenadas
            )
        }
        .sortedBy { it.nombre.lowercase() }
