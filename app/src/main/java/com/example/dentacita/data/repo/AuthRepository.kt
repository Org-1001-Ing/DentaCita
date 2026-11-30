package com.example.dentacita.data.repo

import com.example.dentacita.data.model.Perfil
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

/** Usuario de la app, independiente de dónde se guarden los datos. */
data class Usuario(val uid: String, val correo: String, val nombre: String)

interface AuthRepository {
    val usuarioActual: Usuario?

    /** Emite el usuario cada vez que cambia la sesión (o null al cerrarla). */
    val usuario: Flow<Usuario?>
    suspend fun iniciarSesion(correo: String, contrasena: String)
    suspend fun registrar(nombre: String, consultorio: String, correo: String, contrasena: String)
    suspend fun recuperarContrasena(correo: String)
    fun cerrarSesion()
}

// ---------- Firebase Authentication ----------

private fun FirebaseUser.aUsuario() = Usuario(uid, email.orEmpty(), displayName.orEmpty())

class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val perfiles: PerfilRepository
) : AuthRepository {
    override val usuarioActual: Usuario? get() = auth.currentUser?.aUsuario()

    override val usuario: Flow<Usuario?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.aUsuario()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun iniciarSesion(correo: String, contrasena: String) {
        auth.signInWithEmailAndPassword(correo.trim(), contrasena).await()
    }

    override suspend fun registrar(nombre: String, consultorio: String, correo: String, contrasena: String) {
        val resultado = auth.createUserWithEmailAndPassword(correo.trim(), contrasena).await()
        val user = resultado.user ?: return
        user.updateProfile(userProfileChangeRequest { displayName = nombre.trim() }).await()
        perfiles.guardar(
            user.uid,
            Perfil(nombre = nombre.trim(), consultorio = consultorio.trim(), correo = correo.trim())
        )
    }

    override suspend fun recuperarContrasena(correo: String) {
        auth.sendPasswordResetEmail(correo.trim()).await()
    }

    override fun cerrarSesion() = auth.signOut()
}

// ---------- Modo local (sin Firebase): siempre hay un único usuario ----------

class LocalAuthRepository : AuthRepository {
    private val local = Usuario(uid = "local", correo = "", nombre = "")
    override val usuarioActual: Usuario = local
    override val usuario: Flow<Usuario?> = flowOf(local)
    override suspend fun iniciarSesion(correo: String, contrasena: String) = Unit
    override suspend fun registrar(nombre: String, consultorio: String, correo: String, contrasena: String) = Unit
    override suspend fun recuperarContrasena(correo: String) =
        throw UnsupportedOperationException("En modo local no hay cuentas. Configura Firebase para usarlas.")
    override fun cerrarSesion() = Unit
}

/** Traduce los errores de Firebase a mensajes entendibles en español. */
fun Throwable.mensajeAmigable(): String = when (this) {
    is FirebaseNetworkException -> "Sin conexión a internet. Revisa tu red e intenta de nuevo."
    is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera un momento e intenta otra vez."
    is FirebaseAuthException -> when (errorCode) {
        "ERROR_INVALID_EMAIL" -> "El correo no tiene un formato válido."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" ->
            "Correo o contraseña incorrectos."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Ya existe una cuenta con ese correo."
        "ERROR_WEAK_PASSWORD" -> "La contraseña es muy débil (mínimo 6 caracteres)."
        "ERROR_USER_DISABLED" -> "Esta cuenta fue deshabilitada."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Activa el inicio de sesión con correo en la consola de Firebase (Authentication)."
        else -> localizedMessage ?: "Error de autenticación."
    }
    else -> localizedMessage ?: "Ocurrió un error inesperado."
}
