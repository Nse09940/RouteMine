package com.routemine.mobile

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension

fun main() = application {
    Window(
        title = "RouteMine",
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 960.dp, height = 760.dp),
    ) {
        LaunchedEffect(window) { window.minimumSize = Dimension(480, 480) }
        App("http://localhost:8080")
    }
}
