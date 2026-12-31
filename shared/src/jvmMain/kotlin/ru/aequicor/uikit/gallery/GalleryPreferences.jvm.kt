package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import java.util.prefs.Preferences

@Composable
internal actual fun rememberGalleryPreferences(): GalleryPreferences = remember {
    DesktopPreferences("ru/aequicor/aurora/gallery")
}

internal class DesktopPreferences(node: String) : GalleryPreferences {
    private val store by lazy { Preferences.userRoot().node(node) }

    override fun read(key: String): String? = store.get(key, null)

    override fun write(key: String, value: String) {
        store.put(key, value)
        store.flush()
    }
}

@Composable
internal actual fun GalleryDocument(language: String, background: Color) = Unit
