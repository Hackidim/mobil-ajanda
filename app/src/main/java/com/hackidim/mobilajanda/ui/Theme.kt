package com.hackidim.mobilajanda.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Konsept A — Şantiye Grafit: sıcak amber vurgu, grafit yüzeyler, açık temada kireç taşı zemin.
private val Graphite = Color(0xFF202326)
private val Graphite2 = Color(0xFF2A2F33)
private val Amber = Color(0xFFD98B46)
private val LimeStone = Color(0xFFF3F2EF)
private val Ink = Color(0xFF25292C)
private val Muted = Color(0xFF747A7D)
private val Success = Color(0xFF3D8668)
private val Danger = Color(0xFFB84E45)

private val LightColors = lightColorScheme(
    primary = Graphite,
    onPrimary = Color.White,
    secondary = Amber,
    onSecondary = Graphite,
    background = LimeStone,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE8E6E1),
    onSurfaceVariant = Muted,
    error = Danger,
    outline = Color(0xFFD5D2CC)
)

private val DarkColors = darkColorScheme(
    primary = Amber,
    onPrimary = Graphite,
    secondary = Color(0xFFE5A66D),
    onSecondary = Graphite,
    background = Graphite,
    onBackground = Color(0xFFF2F0EC),
    surface = Graphite2,
    onSurface = Color(0xFFF2F0EC),
    surfaceVariant = Color(0xFF343A3E),
    onSurfaceVariant = Color(0xFFB5B8B8),
    error = Color(0xFFFF8A80),
    outline = Color(0xFF4B5256)
)

@Composable
fun MobilAjandaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}