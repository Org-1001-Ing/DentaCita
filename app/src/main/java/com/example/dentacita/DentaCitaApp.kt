package com.example.dentacita

import android.app.Application
import android.content.Context
import com.example.dentacita.data.prefs.Preferencias
import com.example.dentacita.data.repo.AuthRepository
import com.example.dentacita.data.repo.CitasRepository
import com.example.dentacita.data.repo.FirebaseAuthRepository
import com.example.dentacita.data.repo.FirestoreCitasRepository
import com.example.dentacita.data.repo.FirestorePerfilRepository
import com.example.dentacita.data.repo.LocalAuthRepository
import com.example.dentacita.data.repo.LocalCitasRepository
import com.example.dentacita.data.repo.LocalPerfilRepository
import com.example.dentacita.data.repo.PerfilRepository
import com.example.dentacita.notificaciones.crearCanalNotificaciones
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DentaCitaApp : Application() {

    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
        crearCanalNotificaciones(this)
    }
}

/**
 * Dependencias compartidas de la app (inyección manual, sin librerías extra).
 *
 * Si existe app/google-services.json se usa Firebase (cuentas + Firestore).
 * Si no, la app funciona en **modo local**: sin login y con las citas guardadas en el teléfono.
 */
class Contenedor(context: Context) {
    private val app = context.applicationContext

    val preferencias = Preferencias(app)

    /** true si falta app/google-services.json (Firebase no se inicializó). */
    val modoLocal: Boolean = FirebaseApp.getApps(app).isEmpty()

    private val firestore by lazy { FirebaseFirestore.getInstance() }

    val perfilRepo: PerfilRepository by lazy {
        if (modoLocal) LocalPerfilRepository(app) else FirestorePerfilRepository(firestore)
    }
    val citasRepo: CitasRepository by lazy {
        if (modoLocal) LocalCitasRepository(app) else FirestoreCitasRepository(firestore)
    }
    val authRepo: AuthRepository by lazy {
        if (modoLocal) LocalAuthRepository() else FirebaseAuthRepository(FirebaseAuth.getInstance(), perfilRepo)
    }
}

val Context.contenedor: Contenedor
    get() = (applicationContext as DentaCitaApp).contenedor
