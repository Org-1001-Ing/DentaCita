package com.example.dentacita.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dentacita.data.model.EstadoCita
import com.example.dentacita.ui.theme.Amber
import com.example.dentacita.ui.theme.BrandGradient
import com.example.dentacita.ui.theme.Coral
import com.example.dentacita.ui.theme.Leaf
import com.example.dentacita.ui.theme.LocalTemaOscuro
import com.example.dentacita.ui.theme.PaletaAvatares
import com.example.dentacita.ui.theme.Sky
import com.example.dentacita.util.inicialesDe
import kotlin.math.abs

// ---------- Colores por estado ----------

data class ColoresEstado(val fondo: Color, val texto: Color, val acento: Color)

@Composable
fun coloresEstado(estado: EstadoCita): ColoresEstado {
    val oscuro = LocalTemaOscuro.current
    return when (estado) {
        EstadoCita.COMPLETADA -> ColoresEstado(
            Leaf.copy(alpha = 0.16f), if (oscuro) Color(0xFF7FE0AE) else Color(0xFF1B6E47), Leaf
        )
        EstadoCita.CANCELADA -> ColoresEstado(
            Coral.copy(alpha = 0.16f), if (oscuro) Color(0xFFFFB3AC) else Color(0xFF9C2F27), Coral
        )
        EstadoCita.CONFIRMADA -> ColoresEstado(
            Sky.copy(alpha = 0.16f), if (oscuro) Color(0xFFAACBFF) else Color(0xFF0B4FB3), Sky
        )
        EstadoCita.PENDIENTE -> ColoresEstado(
            Amber.copy(alpha = 0.20f), if (oscuro) Color(0xFFFFCB80) else Color(0xFF7A4B00), Amber
        )
    }
}

@Composable
fun EstadoChip(estado: EstadoCita, modifier: Modifier = Modifier) {
    val c = coloresEstado(estado)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(c.fondo)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(c.acento))
        Text(
            estado.etiqueta,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = c.texto
        )
    }
}

// ---------- Avatar con iniciales ----------

fun colorAvatar(nombre: String): Color =
    PaletaAvatares[abs(nombre.trim().lowercase().hashCode()) % PaletaAvatares.size]

@Composable
fun Avatar(nombre: String, modifier: Modifier = Modifier, tamano: Dp = 40.dp) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(colorAvatar(nombre)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            inicialesDe(nombre),
            fontSize = (tamano.value * 0.38f).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

// ---------- Encabezados con degradado ----------

/** Encabezado con el degradado de marca y círculos decorativos. */
@Composable
fun EncabezadoGradiente(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(BrandGradient)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.95f, size.height * 0.05f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.05f, size.height * 0.98f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
fun TituloEncabezado(titulo: String, subtitulo: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
            }
            Text(
                titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        trailing?.invoke()
    }
}

/** Barra superior con degradado (contenido blanco) para pantallas secundarias. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    onBack: () -> Unit,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Box(Modifier.background(BrandGradient)) {
        TopAppBar(
            title = { Text(titulo, fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = acciones,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White
            )
        )
    }
}

/** Tarjeta translúcida para usar encima del degradado. */
@Composable
fun StatGlass(etiqueta: String, valor: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
        Text(
            etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}

// ---------- Otros ----------

/** clickable sin el efecto de onda (para textos tipo enlace). */
@Composable
fun Modifier.clickableSinRipple(onClick: () -> Unit): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )

@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    accion: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icono, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (accion != null) {
            Spacer(Modifier.height(16.dp))
            accion()
        }
    }
}

@Composable
fun BotonContacto(
    icono: ImageVector,
    texto: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        trailing?.invoke()
    }
}

@Composable
fun Contador(valor: Int) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            "$valor",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
