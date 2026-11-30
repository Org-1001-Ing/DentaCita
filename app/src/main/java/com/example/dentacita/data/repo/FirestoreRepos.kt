package com.example.dentacita.data.repo

import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.Perfil
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/*
 * Estructura en Cloud Firestore:
 *
 *   usuarios/{uid}                -> Perfil del consultorio
 *   usuarios/{uid}/citas/{citaId} -> Cada cita
 *
 * Firestore guarda una copia local (caché offline), así que la app funciona sin
 * internet y sincroniza cuando vuelve la conexión.
 */

class FirestoreCitasRepository(private val db: FirebaseFirestore) : CitasRepository {

    private fun coleccion(uid: String) =
        db.collection("usuarios").document(uid).collection("citas")

    override fun observar(uid: String): Flow<List<Cita>> = callbackFlow {
        val registro = coleccion(uid)
            .orderBy("fechaHora", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error); return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.aCita() }.orEmpty())
            }
        awaitClose { registro.remove() }
    }

    override suspend fun obtenerTodas(uid: String): List<Cita> =
        coleccion(uid).get().await().documents.mapNotNull { it.aCita() }

    override fun conId(uid: String, cita: Cita): Cita =
        if (cita.id.isNotBlank()) cita else cita.copy(id = coleccion(uid).document().id)

    override suspend fun guardar(uid: String, cita: Cita) {
        require(cita.id.isNotBlank())
        coleccion(uid).document(cita.id).set(cita.aMapa()).await()
    }

    override suspend fun cambiarEstado(uid: String, id: String, estado: EstadoCita) {
        coleccion(uid).document(id).update("estado", estado.name).await()
    }

    override suspend fun eliminar(uid: String, id: String) {
        coleccion(uid).document(id).delete().await()
    }
}

class FirestorePerfilRepository(private val db: FirebaseFirestore) : PerfilRepository {

    private fun doc(uid: String) = db.collection("usuarios").document(uid)

    override fun observar(uid: String): Flow<Perfil?> = callbackFlow {
        val registro = doc(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error); return@addSnapshotListener
            }
            trySend(
                snap?.takeIf { it.exists() }?.let {
                    Perfil(
                        nombre = it.getString("nombre").orEmpty(),
                        consultorio = it.getString("consultorio").orEmpty(),
                        correo = it.getString("correo").orEmpty()
                    )
                }
            )
        }
        awaitClose { registro.remove() }
    }

    override suspend fun guardar(uid: String, perfil: Perfil) {
        doc(uid).set(
            mapOf(
                "nombre" to perfil.nombre,
                "consultorio" to perfil.consultorio,
                "correo" to perfil.correo
            ),
            SetOptions.merge()
        ).await()
    }
}

// ---------- Conversión Cita <-> documento ----------

private fun Cita.aMapa(): Map<String, Any> = mapOf(
    "paciente" to paciente,
    "telefono" to telefono,
    "motivo" to motivo,
    "fechaHora" to fechaHora,
    "duracionMin" to duracionMin,
    "costo" to costo,
    "notas" to notas,
    "estado" to estado.name,
    "creadaEn" to creadaEn
)

private fun DocumentSnapshot.aCita(): Cita? {
    val fecha = getLong("fechaHora") ?: return null
    return Cita(
        id = id,
        paciente = getString("paciente").orEmpty(),
        telefono = getString("telefono").orEmpty(),
        motivo = getString("motivo").orEmpty(),
        fechaHora = fecha,
        duracionMin = getLong("duracionMin")?.toInt() ?: 30,
        costo = getDouble("costo") ?: 0.0,
        notas = getString("notas").orEmpty(),
        estado = EstadoCita.desde(getString("estado")),
        creadaEn = getLong("creadaEn") ?: 0L
    )
}
