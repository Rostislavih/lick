package com.rostis.lick

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.rostis.lick.di.initKoin

fun main() {
    initKoin()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Lick",
        ) {
            App()
        }
    }
}
