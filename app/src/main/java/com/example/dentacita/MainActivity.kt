package com.example.dentacita

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.dentacita.notificaciones.EXTRA_CITA_ID
import com.example.dentacita.notificaciones.notificacionesPermitidas
import com.example.dentacita.ui.navegacion.AppNav
import com.example.dentacita.ui.theme.DentaCitaTheme

class MainActivity : ComponentActivity() {

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Cita a abrir cuando la app se lanza desde una notificación. */
    private var citaIdNotificacion by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) citaIdNotificacion = intent.getStringExtra(EXTRA_CITA_ID)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificacionesPermitidas(this)) {
            pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Todas las pantallas tienen encabezado con degradado oscuro → iconos claros
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))

        val c = contenedor
        setContent {
            val tema by c.preferencias.tema.collectAsState()
            DentaCitaTheme(modo = tema) {
                // Sin google-services.json la app funciona en modo local (ver Contenedor)
                AppNav(
                    citaIdNotificacion = citaIdNotificacion,
                    onNotificacionAtendida = { citaIdNotificacion = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_CITA_ID)?.let { citaIdNotificacion = it }
    }
}
