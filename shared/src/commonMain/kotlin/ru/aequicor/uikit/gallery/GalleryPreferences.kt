package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.tokens.GalleryLanguage

interface GalleryPreferences {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

@Composable
internal expect fun rememberGalleryPreferences(): GalleryPreferences

@Composable
internal expect fun GalleryDocument(language: String, background: Color)

/** Only explicit choices are stored. */
internal class GallerySettings(private val preferences: GalleryPreferences) {
    private val themeKey = "theme"
    private val paletteKey = "palette"
    private val languageKey = "language"

    fun theme(): ThemeMode = when (read(themeKey)) {
        "dark" -> ThemeMode.AuroraDark
        else -> ThemeMode.AuroraLight
    }

    fun palette(): AuroraPalette = if (read(paletteKey) == "monochrome") AuroraPalette.Monochrome else AuroraPalette.Classic
    fun savePalette(value: AuroraPalette) = write(paletteKey, value.name.lowercase())

    fun language(): GalleryLanguage =
        GalleryLanguage.fromCode(read(languageKey)) ?: GalleryLanguage.Default

    fun saveTheme(mode: ThemeMode) = write(themeKey, if (mode.isDark) "dark" else "light")
    fun saveLanguage(language: GalleryLanguage) = write(languageKey, language.code)

    // Local storage may be unavailable. In that case the selection still works for this session.
    private fun read(key: String): String? = runCatching { preferences.read(key) }.getOrNull()

    private fun write(key: String, value: String) {
        runCatching { preferences.write(key, value) }
    }
}
