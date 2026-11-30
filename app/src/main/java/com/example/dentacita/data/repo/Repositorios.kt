package com.example.dentacita.data.repo

import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.Perfil
import kotlinx.coroutines.flow.Flow

/** Fuente de citas: Firestore (nube) o archivo local (modo sin Firebase). */
interface CitasRepository {
    /** Lista de citas en tiempo real, ordenadas por fecha. */
    fun observar(uid: String): Flow<List<Cita>>

    /** Lectura puntual (usada al reiniciar el teléfono para reprogramar alarmas). */
    suspend fun obtenerTodas(uid: String): List<Cita>

    /** Asigna un id nuevo si la cita no lo tiene. */
    fun conId(uid: String, cita: Cita): Cita
    suspend fun guardar(uid: String, cita: Cita)
    suspend fun cambiarEstado(uid: String, id: String, estado: EstadoCita)
    suspend fun eliminar(uid: String, id: String)
}

interface PerfilRepository {
    fun observar(uid: String): Flow<Perfil?>
    suspend fun guardar(uid: String, perfil: Perfil)
}
