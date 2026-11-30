package com.example.dentacita.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Paleta de marca (versión más intensa)
val Ink = Color(0xFF031A20)
val Teal = Color(0xFF00707F)
val Aqua = Color(0xFF00D1DE)
val Cobalt = Color(0xFF0072C6)
val Mint = Color(0xFF7CF5E3)

// Colores de estado
val Amber = Color(0xFFF5A83A)
val Leaf = Color(0xFF2FA36B)
val Coral = Color(0xFFE5645A)
val Sky = Color(0xFF3D8BFD)

/** Colores para gráficas (estadísticas). */
val PaletaGraficas = listOf(
    Color(0xFF00A3B4), Color(0xFF0072C6), Color(0xFFF5A83A), Color(0xFF2FA36B),
    Color(0xFFE5645A), Color(0xFF8E6CEF), Color(0xFF0FA3B1), Color(0xFFD6589F)
)

// Paleta para avatares (familia azul-turquesa, siempre combina)
val PaletaAvatares = listOf(
    Teal,
    Cobalt,
    Color(0xFF0FA3B1),
    Color(0xFF045C74),
    Color(0xFF3E7CB1),
    Color(0xFF017C89)
)

val BrandGradient = Brush.linearGradient(listOf(Ink, Teal, Cobalt))

val LightColors = lightColorScheme(
    primary = Color(0xFF00707F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEEF2),
    onPrimaryContainer = Color(0xFF00363B),
    secondary = Color(0xFF0072C6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E4FF),
    onSecondaryContainer = Color(0xFF001C3A),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE6BF),
    onTertiaryContainer = Color(0xFF2C1A00),
    background = Color(0xFFF2FAFB),
    onBackground = Color(0xFF0F1D1F),
    surface = Color(0xFFF2FAFB),
    onSurface = Color(0xFF0F1D1F),
    surfaceVariant = Color(0xFFD7E6E8),
    onSurfaceVariant = Color(0xFF3B4A4C),
    surfaceContainerLowest = Color.White,
    outline = Color(0xFF6B7B7D),
    outlineVariant = Color(0xFFBFD0D2),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF5FE1EF),
    onPrimary = Color(0xFF00363B),
    primaryContainer = Color(0xFF004F56),
    onPrimaryContainer = Color(0xFFCDEEF2),
    secondary = Color(0xFF9FCBFF),
    onSecondary = Color(0xFF00325C),
    secondaryContainer = Color(0xFF004884),
    onSecondaryContainer = Color(0xFFD3E4FF),
    tertiary = Color(0xFFFFB955),
    onTertiary = Color(0xFF472A00),
    tertiaryContainer = Color(0xFF654000),
    onTertiaryContainer = Color(0xFFFFE6BF),
    background = Color(0xFF0A1416),
    onBackground = Color(0xFFDBE7E9),
    surface = Color(0xFF0A1416),
    onSurface = Color(0xFFDBE7E9),
    surfaceVariant = Color(0xFF3B4A4C),
    onSurfaceVariant = Color(0xFFBBCACC),
    surfaceContainerLowest = Color(0xFF122023),
    outline = Color(0xFF859597),
    outlineVariant = Color(0xFF3B4A4C),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)