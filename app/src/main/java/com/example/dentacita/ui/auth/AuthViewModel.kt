package com.example.dentacita.ui.auth

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dentacita.contenedor
import com.example.dentacita.data.repo.mensajeAmigable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val aviso: String? = null
)

fun correoValido(correo: String) = Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches()

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.contenedor.authRepo

    private val _ui = MutableStateFlow(AuthUiState())
    val ui: StateFlow<AuthUiState> = _ui.asStateFlow()

    fun limpiarMensajes() = _ui.update { it.copy(error = null, aviso = null) }

    private fun ejecutar(aviso: String? = null, accion: suspend () -> Unit, alTerminar: () -> Unit = {}) {
        if (_ui.value.cargando) return
        _ui.value = AuthUiState(cargando = true)
        viewModelScope.launch {
            try {
                accion()
                _ui.value = AuthUiState(aviso = aviso)
                alTerminar()
            } catch (e: Exception) {
                _ui.value = AuthUiState(error = e.mensajeAmigable())
            }
        }
    }

    fun iniciarSesion(correo: String, contrasena: String, onOk: () -> Unit) =
        ejecutar(accion = { repo.iniciarSesion(correo, contrasena) }, alTerminar = onOk)

    fun registrar(nombre: String, consultorio: String, correo: String, contrasena: String, onOk: () -> Unit) =
        ejecutar(accion = { repo.registrar(nombre, consultorio, correo, contrasena) }, alTerminar = onOk)

    fun recuperar(correo: String) =
        ejecutar(
            aviso = "Te enviamos un correo a ${correo.trim()} para restablecer tu contraseña.",
            accion = { repo.recuperarContrasena(correo) }
        )
}
