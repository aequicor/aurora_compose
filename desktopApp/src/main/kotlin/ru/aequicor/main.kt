package ru.aequicor

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import ru.aequicor.uikit.tokens.AuroraStrings

fun main() = application {
    val windowState = rememberWindowState(size = DpSize(1280.dp, 840.dp))
    Window(
        onCloseRequest = ::exitApplication,
        title = AuroraStrings.AppName.text,
        state = windowState,
    ) {
        App()
    }
}
