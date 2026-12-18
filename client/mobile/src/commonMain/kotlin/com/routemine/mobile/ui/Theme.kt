package com.routemine.mobile.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val Ink = Color(0xFF14213D)
internal val Blue = Color(0xFF2563EB)
internal val PressedBlue = Color(0xFF1D4ED8)
internal val Sky = Color(0xFFEAF2FF)
internal val Muted = Color(0xFF64748B)
internal val Fog = Color(0xFFEBEFF6)
internal val Paper = Color(0xFFF5F7FB)
internal val Line = Color(0xFFDFE6F0)
internal val Green = Color(0xFF087450)
internal val Amber = Color(0xFFA64609)
internal val Wide = staticCompositionLocalOf { false }

private val colors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = Sky,
    onPrimaryContainer = PressedBlue,
    secondary = Muted,
    secondaryContainer = Sky,
    onSecondaryContainer = PressedBlue,
    surface = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Fog,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    background = Paper,
    onBackground = Ink,
    outline = Color(0xFF8898B0),
    outlineVariant = Line,
    error = Color(0xFFB42336),
    errorContainer = Color(0xFFFFECEF),
    onErrorContainer = Color(0xFF8F1529),
)

private val shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
internal fun RouteMineTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, shapes = shapes, content = content)
