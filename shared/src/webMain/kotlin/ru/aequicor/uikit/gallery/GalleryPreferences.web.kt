package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable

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

internal actual fun setDocumentLanguage(code: String): Unit = js("document.documentElement.lang = code")
