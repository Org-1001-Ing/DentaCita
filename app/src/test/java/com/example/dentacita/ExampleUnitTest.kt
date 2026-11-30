package com.example.dentacita

import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.agruparPacientes
import com.example.dentacita.util.inicialesDe
import com.example.dentacita.util.minutosATexto
import com.example.dentacita.util.telefonoWhatsApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicaCitasTest {
    private val hora = 60 * 60_000L

    @Test
    fun empalmes_detectaTraslape() {
        val a = Cita(id = "a", fechaHora = 10 * hora, duracionMin = 60)
        val b = Cita(id = "b", fechaHora = 10 * hora + 30 * 60_000L, duracionMin = 30)
        val c = Cita(id = "c", fechaHora = 11 * hora, duracionMin = 30)
        assertTrue(a.seEmpalmaCon(b))
        assertFalse(a.seEmpalmaCon(c)) // termina justo cuando empieza la otra
        assertFalse(a.seEmpalmaCon(a)) // una cita no se empalma consigo misma
    }

    @Test
    fun pacientes_seAgrupanSinImportarMayusculasNiEspacios() {
        val citas = listOf(
            Cita(id = "1", paciente = "Ana López", telefono = "7441234567", fechaHora = 1, costo = 500.0, estado = EstadoCita.COMPLETADA),
            Cita(id = "2", paciente = "  ana   lópez ", fechaHora = 2),
            Cita(id = "3", paciente = "Luis", fechaHora = 3)
        )
        val pacientes = citas.agruparPacientes()
        assertEquals(2, pacientes.size)
        val ana = pacientes.first { it.nombre.lowercase().startsWith("ana") }
        assertEquals(2, ana.total)
        assertEquals("7441234567", ana.telefono)
        assertEquals(500.0, ana.gastado, 0.001)
    }

    @Test
    fun formatos() {
        assertEquals("30 min", minutosATexto(30))
        assertEquals("1 h 30 min", minutosATexto(90))
        assertEquals("1 día", minutosATexto(1440))
        assertEquals("AL", inicialesDe("ana lópez"))
        assertEquals("527441234567", telefonoWhatsApp("744 123 4567"))
        assertEquals("15551234567", telefonoWhatsApp("+1 555 123 4567"))
    }
}
