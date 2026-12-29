package ru.aequicor

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import ru.aequicor.uikit.gallery.BrowserGallery

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        BrowserGallery { App() }
    }
}
