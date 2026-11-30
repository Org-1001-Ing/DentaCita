package com.example.dentacita.ui.navegacion

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.dentacita.contenedor
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.ui.auth.AuthViewModel
import com.example.dentacita.ui.auth.LoginScreen
import com.example.dentacita.ui.auth.RegistroScreen
import com.example.dentacita.ui.citas.AgendaScreen
import com.example.dentacita.ui.citas.CitasViewModel
import com.example.dentacita.ui.citas.DetalleCitaScreen
import com.example.dentacita.ui.citas.EventoUi
import com.example.dentacita.ui.citas.FormCitaScreen
import com.example.dentacita.ui.estadisticas.EstadisticasScreen
import com.example.dentacita.ui.pacientes.HistorialPacienteScreen
import com.example.dentacita.ui.pacientes.PacientesScreen
import com.example.dentacita.ui.perfil.PerfilScreen
import java.time.LocalDate

object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val AGENDA = "agenda"
    const val PACIENTES = "pacientes"
    const val ESTADISTICAS = "estadisticas"
    const val PERFIL = "perfil"
    const val FORM = "form?id={id}&paciente={paciente}&fecha={fecha}"
    const val DETALLE = "detalle/{id}"
    const val PACIENTE = "paciente/{nombre}"

    fun form(id: String? = null, paciente: String? = null, fecha: LocalDate? = null) = buildString {
        append("form?fecha=${fecha?.toEpochDay() ?: -1}")
        if (id != null) append("&id=${Uri.encode(id)}")
        if (paciente != null) append("&paciente=${Uri.encode(paciente)}")
    }

    fun detalle(id: String) = "detalle/${Uri.encode(id)}"
    fun paciente(nombre: String) = "paciente/${Uri.encode(nombre)}"
}

private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector, val iconoSel: ImageVector)

private val PESTANAS = listOf(
    Pestana(Rutas.AGENDA, "Agenda", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    Pestana(Rutas.PACIENTES, "Pacientes", Icons.Outlined.Groups, Icons.Rounded.Groups),
    Pestana(Rutas.ESTADISTICAS, "Estadísticas", Icons.Outlined.Insights, Icons.Rounded.Insights),
    Pestana(Rutas.PERFIL, "Perfil", Icons.Outlined.Person, Icons.Rounded.Person)
)

@Composable
fun AppNav(citaIdNotificacion: String?, onNotificacionAtendida: () -> Unit) {
    val contexto = LocalContext.current
    val authRepo = contexto.contenedor.authRepo
    val nav = rememberNavController()
    val citasVm: CitasViewModel = viewModel()
    val authVm: AuthViewModel = viewModel()
    val snackbar = remember { SnackbarHostState() }

    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val inicio = remember { if (authRepo.usuarioActual != null) Rutas.AGENDA else Rutas.LOGIN }

    // Si la sesión se cierra (o expira) se vuelve al login
    LaunchedEffect(Unit) {
        authRepo.usuario.collect { usuario ->
            val enAuth = nav.currentDestination?.route in setOf(Rutas.LOGIN, Rutas.REGISTRO)
            if (usuario == null && !enAuth && nav.currentDestination != null) {
                nav.navigate(Rutas.LOGIN) { popUpTo(0) { inclusive = true } }
            }
        }
    }

    // Al tocar una notificación se abre el detalle de esa cita
    LaunchedEffect(citaIdNotificacion, rutaActual) {
        if (citaIdNotificacion != null && authRepo.usuarioActual != null && rutaActual != null &&
            rutaActual !in setOf(Rutas.LOGIN, Rutas.REGISTRO)
        ) {
            if (citaIdNotificacion != "prueba") nav.navigate(Rutas.detalle(citaIdNotificacion))
            onNotificacionAtendida()
        }
    }

    // Mensajes y "Deshacer"
    LaunchedEffect(Unit) {
        citasVm.eventos.collect { e ->
            when (e) {
                is EventoUi.Mensaje -> snackbar.showSnackbar(e.texto, duration = SnackbarDuration.Short)
                is EventoUi.Eliminada -> {
                    val r = snackbar.showSnackbar(
                        "Cita de ${e.cita.paciente} eliminada", actionLabel = "Deshacer",
                        duration = SnackbarDuration.Long
                    )
                    if (r == SnackbarResult.ActionPerformed) citasVm.restaurar(e.cita)
                }
                is EventoUi.EstadoCambiado -> {
                    val texto = when (e.nuevo) {
                        EstadoCita.COMPLETADA -> "¡Consulta completada! ✔"
                        EstadoCita.CANCELADA -> "Cita cancelada"
                        EstadoCita.CONFIRMADA -> "Cita confirmada por el paciente"
                        EstadoCita.PENDIENTE -> "Cita reactivada"
                    }
                    val r = snackbar.showSnackbar(texto, actionLabel = "Deshacer", duration = SnackbarDuration.Short)
                    if (r == SnackbarResult.ActionPerformed) {
                        citasVm.cambiarEstado(e.anterior.copy(estado = e.nuevo), e.anterior.estado, avisar = false)
                    }
                }
            }
        }
    }

    val mostrarBarra = rutaActual in PESTANAS.map { it.ruta }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            AnimatedVisibility(
                visible = mostrarBarra,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    PESTANAS.forEach { p ->
                        val sel = rutaActual == p.ruta
                        NavigationBarItem(
                            selected = sel,
                            onClick = { nav.irAPestana(p.ruta) },
                            icon = { Icon(if (sel) p.iconoSel else p.icono, contentDescription = p.titulo) },
                            label = { Text(p.titulo) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = inicio,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
            enterTransition = { fadeIn() + slideInHorizontally { it / 10 } },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() + slideOutHorizontally { it / 10 } }
        ) {
            composable(Rutas.LOGIN) {
                LoginScreen(
                    vm = authVm,
                    onLoginExitoso = { nav.navigate(Rutas.AGENDA) { popUpTo(0) { inclusive = true } } },
                    onIrARegistro = { nav.navigate(Rutas.REGISTRO) }
                )
            }
            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    vm = authVm,
                    onRegistrado = { nav.navigate(Rutas.AGENDA) { popUpTo(0) { inclusive = true } } },
                    onVolver = { nav.popBackStack() }
                )
            }

            // ---------- Pestañas ----------
            composable(Rutas.AGENDA) {
                AgendaScreen(
                    vm = citasVm,
                    onNueva = { fecha -> nav.navigate(Rutas.form(fecha = fecha)) },
                    onAbrir = { nav.navigate(Rutas.detalle(it)) },
                    onEditar = { nav.navigate(Rutas.form(id = it)) }
                )
            }
            composable(Rutas.PACIENTES) {
                PacientesScreen(citasVm, onAbrirPaciente = { nav.navigate(Rutas.paciente(it)) })
            }
            composable(Rutas.ESTADISTICAS) { EstadisticasScreen(citasVm) }
            composable(Rutas.PERFIL) { PerfilScreen(citasVm) }

            // ---------- Secundarias ----------
            composable(
                route = Rutas.FORM,
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("paciente") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("fecha") { type = NavType.LongType; defaultValue = -1L }
                )
            ) { e ->
                val fecha = e.arguments?.getLong("fecha")?.takeIf { it >= 0 }?.let(LocalDate::ofEpochDay)
                FormCitaScreen(
                    vm = citasVm,
                    id = e.arguments?.getString("id"),
                    pacienteInicial = e.arguments?.getString("paciente"),
                    fechaInicial = fecha,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Rutas.DETALLE, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                DetalleCitaScreen(
                    vm = citasVm,
                    id = id,
                    onBack = { nav.popBackStack() },
                    onEditar = { nav.navigate(Rutas.form(id = id)) },
                    onReagendar = { nav.navigate(Rutas.form(paciente = it)) },
                    onVerPaciente = { nav.navigate(Rutas.paciente(it)) }
                )
            }
            composable(Rutas.PACIENTE, arguments = listOf(navArgument("nombre") { type = NavType.StringType })) { e ->
                HistorialPacienteScreen(
                    vm = citasVm,
                    nombre = e.arguments?.getString("nombre").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onAbrirCita = { nav.navigate(Rutas.detalle(it)) },
                    onEditarCita = { nav.navigate(Rutas.form(id = it)) },
                    onNuevaCita = { nav.navigate(Rutas.form(paciente = it)) }
                )
            }
        }
    }
}

private fun NavHostController.irAPestana(ruta: String) {
    navigate(ruta) {
        // La agenda siempre es la raíz de la sección principal (tras el login)
        popUpTo(Rutas.AGENDA) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
