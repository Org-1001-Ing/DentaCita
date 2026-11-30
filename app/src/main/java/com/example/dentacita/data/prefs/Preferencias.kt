package com.example.dentacita.data.prefs

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ModoTema(val etiqueta: String) { SISTEMA("Sistema"), CLARO("Claro"), OSCURO("Oscuro") }

/** Ajustes locales del dispositivo (tema y recordatorios). */
class Preferencias(context: Context) {
    private val sp = context.getSharedPreferences("dentacita_prefs", Context.MODE_PRIVATE)

    private val _tema = MutableStateFlow(
        ModoTema.entries.firstOrNull { it.name == sp.getString(K_TEMA, null) } ?: ModoTema.SISTEMA
    )
    val tema: StateFlow<ModoTema> = _tema.asStateFlow()

    private val _recordatoriosActivos = MutableStateFlow(sp.getBoolean(K_ACTIVOS, true))
    val recordatoriosActivos: StateFlow<Boolean> = _recordatoriosActivos.asStateFlow()

    private val _minutosAntes = MutableStateFlow(sp.getInt(K_MINUTOS, 60))
    val minutosAntes: StateFlow<Int> = _minutosAntes.asStateFlow()

    fun cambiarTema(t: ModoTema) {
        sp.edit { putString(K_TEMA, t.name) }; _tema.value = t
    }

    fun cambiarRecordatorios(activos: Boolean) {
        sp.edit { putBoolean(K_ACTIVOS, activos) }; _recordatoriosActivos.value = activos
    }

    fun cambiarMinutosAntes(min: Int) {
        sp.edit { putInt(K_MINUTOS, min) }; _minutosAntes.value = min
    }

    /** IDs de citas con alarma programada (para poder cancelarlas aunque se reinicie la app). */
    var alarmasProgramadas: Set<String>
        get() = sp.getStringSet(K_ALARMAS, emptySet())?.toSet() ?: emptySet()
        set(valor) = sp.edit { putStringSet(K_ALARMAS, valor) }

    private companion object {
        const val K_TEMA = "tema"
        const val K_ACTIVOS = "recordatorios_activos"
        const val K_MINUTOS = "minutos_antes"
        const val K_ALARMAS = "alarmas_programadas"
    }
}

val OPCIONES_AVISO = listOf(15, 30, 60, 120, 1440)
