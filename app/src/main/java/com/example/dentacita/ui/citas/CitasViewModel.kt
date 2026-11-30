package com.example.dentacita.ui.citas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dentacita.contenedor
import com.example.dentacita.data.model.Cita
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.data.model.Perfil
import com.example.dentacita.data.repo.mensajeAmigable
import com.example.dentacita.notificaciones.cancelarTodosLosRecordatorios
import com.example.dentacita.notificaciones.sincronizarRecordatorios
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la lista de citas: `null` en [citas] significa "todavía cargando". */
data class EstadoAgenda(
    val citas: List<Cita>? = null,
    val error: String? = null
) {
    val cargando get() = citas == null && error == null
    val lista get() = citas.orEmpty()
}

sealed interface EventoUi {
    data class Mensaje(val texto: String) : EventoUi
    data class Eliminada(val cita: Cita) : EventoUi
    data class EstadoCambiado(val anterior: Cita, val nuevo: EstadoCita) : EventoUi
}

@OptIn(ExperimentalCoroutinesApi::class)
class CitasViewModel(app: Application) : AndroidViewModel(app) {
    private val c = app.contenedor
    private val repo = c.citasRepo
    private val prefs = c.preferencias
    val modoLocal = c.modoLocal

    private val uid = c.authRepo.usuario.map { it?.uid }.distinctUntilChanged()
    private fun uidActual(): String? = c.authRepo.usuarioActual?.uid

    val agenda: StateFlow<EstadoAgenda> = uid
        .flatMapLatest { id ->
            if (id == null) flowOf(EstadoAgenda(citas = emptyList()))
            else repo.observar(id)
                .map { EstadoAgenda(citas = it) }
                .onStart { emit(EstadoAgenda()) }
                .catch { emit(EstadoAgenda(error = it.mensajeAmigable())) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoAgenda())

    val perfil: StateFlow<Perfil?> = uid
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else c.perfilRepo.observar(id).catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Nombre a mostrar: perfil de Firestore → displayName → parte del correo. */
    val nombreUsuario: StateFlow<String> = perfil
        .map { p ->
            val u = c.authRepo.usuarioActual
            p?.nombre?.takeIf { it.isNotBlank() }
                ?: u?.nombre?.takeIf { it.isNotBlank() }
                ?: u?.correo?.substringBefore('@').orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    private val _eventos = MutableSharedFlow<EventoUi>(extraBufferCapacity = 8)
    val eventos: SharedFlow<EventoUi> = _eventos

    init {
        // Mantiene las alarmas al día cada vez que cambian las citas o los ajustes
        combine(
            agenda.map { it.citas }.filterNotNull(),
            prefs.minutosAntes,
            prefs.recordatoriosActivos
        ) { citas, _, _ -> citas }
            .onEach { if (uidActual() != null) sincronizarRecordatorios(getApplication(), it) }
            .launchIn(viewModelScope)
    }

    fun buscar(id: String): Cita? = agenda.value.lista.find { it.id == id }

    private fun conUid(bloque: suspend (String) -> Unit) {
        val id = uidActual() ?: run {
            _eventos.tryEmit(EventoUi.Mensaje("Tu sesión expiró, vuelve a iniciar sesión"))
            return
        }
        viewModelScope.launch {
            try {
                bloque(id)
            } catch (e: Exception) {
                _eventos.emit(EventoUi.Mensaje(e.mensajeAmigable()))
            }
        }
    }

    /**
     * Guarda (crea o actualiza). La UI no espera al servidor: Firestore aplica el cambio
     * en la caché local al instante y lo sube cuando hay conexión.
     */
    fun guardar(cita: Cita, mensaje: String? = null) {
        val id = uidActual() ?: return
        val final = repo.conId(id, cita)
        if (mensaje != null) _eventos.tryEmit(EventoUi.Mensaje(mensaje))
        conUid { repo.guardar(it, final) }
    }

    fun eliminar(cita: Cita) {
        _eventos.tryEmit(EventoUi.Eliminada(cita))
        conUid { repo.eliminar(it, cita.id) }
    }

    fun restaurar(cita: Cita) = guardar(cita)

    fun cambiarEstado(cita: Cita, estado: EstadoCita, avisar: Boolean = true) {
        if (cita.estado == estado) return
        if (avisar) _eventos.tryEmit(EventoUi.EstadoCambiado(cita, estado))
        conUid { repo.cambiarEstado(it, cita.id, estado) }
    }

    fun actualizarPerfil(nombre: String, consultorio: String) = conUid {
        c.perfilRepo.guardar(
            it,
            Perfil(nombre.trim(), consultorio.trim(), c.authRepo.usuarioActual?.correo.orEmpty())
        )
        _eventos.emit(EventoUi.Mensaje("Perfil actualizado"))
    }

    fun enviarCorreoContrasena() {
        val correo = c.authRepo.usuarioActual?.correo?.ifBlank { null } ?: return
        viewModelScope.launch {
            try {
                c.authRepo.recuperarContrasena(correo)
                _eventos.emit(EventoUi.Mensaje("Enviamos un enlace a $correo"))
            } catch (e: Exception) {
                _eventos.emit(EventoUi.Mensaje(e.mensajeAmigable()))
            }
        }
    }

    fun cerrarSesion() {
        cancelarTodosLosRecordatorios(getApplication())
        c.authRepo.cerrarSesion()
    }
}
