package com.routemine.mobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val Ink = Color(0xFF142F41)
internal val Teal = Color(0xFF006E65)
internal val Mint = Color(0xFFD8F4EA)
internal val Muted = Color(0xFF516775)
internal val Fog = Color(0xFFE9EFF2)
internal val Paper = Color(0xFFF4F7F9)

private val colors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Color(0xFF00564D),
    secondary = Muted,
    secondaryContainer = Fog,
    onSecondaryContainer = Ink,
    surface = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = Fog,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    background = Paper,
    onBackground = Ink,
    outline = Color(0xFF718690),
    outlineVariant = Color(0xFFDDE6E9),
    error = Color(0xFFAB3033),
)

@Composable
internal fun RouteMineTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
