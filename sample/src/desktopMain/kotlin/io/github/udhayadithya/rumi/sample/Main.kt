package io.github.udhayadithya.rumi.sample

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Rumi Sample",
            state = rememberWindowState(width = 1_180.dp, height = 860.dp),
        ) {
            App()
        }
    }
