package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.browser.document

@Composable
internal actual fun rememberGalleryPreferences(): GalleryPreferences = BrowserPreferences

private object BrowserPreferences : GalleryPreferences {
    override fun read(key: String): String? = readLocal("aurora.gallery.$key")

    override fun write(key: String, value: String) = writeLocal("aurora.gallery.$key", value)
}

// Catch storage restrictions in JS before they cross the Wasm boundary.
private fun readLocal(key: String): String? =
    js("(() => { try { return window.localStorage.getItem(key) } catch (_) { return null } })()")

private fun writeLocal(key: String, value: String): Unit =
    js("(() => { try { window.localStorage.setItem(key, value) } catch (_) {} })()")

@Composable
internal actual fun GalleryDocument(language: String, background: Color) {
    LaunchedEffect(language, background) {
        document.documentElement?.setAttribute("lang", language)
        // The backing buffer can end one physical pixel short of the viewport.
        document.body?.style?.backgroundColor = "#" + (background.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')
    }
}
