package io.github.udhayadithya.rumi.sample

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() =
    application {
        Window(onCloseRequest = ::exitApplication, title = "Rumi Sample") {
            App()
        }
    }
