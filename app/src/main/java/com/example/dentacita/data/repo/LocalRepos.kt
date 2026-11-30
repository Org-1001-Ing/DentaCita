package com.example.dentacita.data.repo

import android.content.Context
import androidx.core.content.edit
import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.Perfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/*
 * Modo local: se usa automáticamente cuando falta app/google-services.json.
 * Las citas se guardan en un archivo JSON dentro del almacenamiento privado de la app,
 * así que solo existen en este teléfono (se pierden al desinstalar).
 */

class LocalCitasRepository(context: Context) : CitasRepository {
    private val archivo = File(context.filesDir, "citas_locales.json")
    private val mutex = Mutex()
    private val citas = MutableStateFlow(leer())

    override fun observar(uid: String): Flow<List<Cita>> = citas.map { l -> l.sortedBy { it.fechaHora } }

    override suspend fun obtenerTodas(uid: String): List<Cita> = citas.value

    override fun conId(uid: String, cita: Cita): Cita =
        if (cita.id.isNotBlank()) cita else cita.copy(id = UUID.randomUUID().toString())

    override suspend fun guardar(uid: String, cita: Cita) = modificar { lista ->
        lista.filterNot { it.id == cita.id } + cita
    }

    override suspend fun cambiarEstado(uid: String, id: String, estado: EstadoCita) = modificar { lista ->
        lista.map { if (it.id == id) it.copy(estado = estado) else it }
    }

    override suspend fun eliminar(uid: String, id: String) = modificar { lista ->
        lista.filterNot { it.id == id }
    }

    private suspend fun modificar(cambio: (List<Cita>) -> List<Cita>) {
        mutex.withLock {
            citas.update(cambio)
            withContext(Dispatchers.IO) { escribir(citas.value) }
        }
    }

    private fun leer(): List<Cita> = try {
        if (!archivo.exists()) emptyList()
        else {
            val arr = JSONArray(archivo.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Cita(
                    id = o.getString("id"),
                    paciente = o.optString("paciente"),
                    telefono = o.optString("telefono"),
                    motivo = o.optString("motivo"),
                    fechaHora = o.getLong("fechaHora"),
                    duracionMin = o.optInt("duracionMin", 30),
                    costo = o.optDouble("costo", 0.0),
                    notas = o.optString("notas"),
                    estado = EstadoCita.desde(o.optString("estado")),
                    creadaEn = o.optLong("creadaEn")
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun escribir(lista: List<Cita>) {
        val arr = JSONArray()
        lista.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("paciente", c.paciente)
                    .put("telefono", c.telefono)
                    .put("motivo", c.motivo)
                    .put("fechaHora", c.fechaHora)
                    .put("duracionMin", c.duracionMin)
                    .put("costo", c.costo)
                    .put("notas", c.notas)
                    .put("estado", c.estado.name)
                    .put("creadaEn", c.creadaEn)
            )
        }
        // Escritura atómica: primero a un temporal y luego se reemplaza
        val tmp = File(archivo.parentFile, archivo.name + ".tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(archivo)) {
            archivo.writeText(arr.toString()); tmp.delete()
        }
    }
}

class LocalPerfilRepository(context: Context) : PerfilRepository {
    private val sp = context.getSharedPreferences("perfil_local", Context.MODE_PRIVATE)
    private val perfil = MutableStateFlow(
        if (sp.contains("nombre")) Perfil(
            nombre = sp.getString("nombre", "").orEmpty(),
            consultorio = sp.getString("consultorio", "").orEmpty()
        ) else null
    )

    override fun observar(uid: String): Flow<Perfil?> = perfil

    override suspend fun guardar(uid: String, perfil: Perfil) {
        sp.edit {
            putString("nombre", perfil.nombre)
            putString("consultorio", perfil.consultorio)
        }
        this.perfil.value = perfil.copy(correo = "")
    }
}
