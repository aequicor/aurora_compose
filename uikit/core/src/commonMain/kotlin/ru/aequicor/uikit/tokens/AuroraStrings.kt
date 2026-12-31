package ru.aequicor.uikit.tokens

import ru.aequicor.uikit.i18n.core.AuroraStrings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class GalleryLanguage(val code: String) {
    Russian("ru"),
    English("en"),
    Spanish("es"),
    French("fr"),
    German("de"),
    Portuguese("pt");

    val nativeName: String get() = AuroraStrings.LanguageName.resolve(this)

    companion object {
        val Default = Russian

        fun fromCode(code: String?): GalleryLanguage? {
            val language = code?.trim()?.substringBefore('-')?.substringBefore('_')
            return entries.firstOrNull { it.code.equals(language, ignoreCase = true) }
        }
    }
}

/** Applications can localize embedded widgets independently from the system language. */
val LocalGalleryLanguage = staticCompositionLocalOf { GalleryLanguage.Default }

/** Resolve lazily so popups, composed titles and the search index share the same keys. */
fun interface LocalizedString {
    fun resolve(language: GalleryLanguage): String

    val ru: String get() = resolve(GalleryLanguage.Russian)
    val en: String get() = resolve(GalleryLanguage.English)
    val text: String
        @Composable @ReadOnlyComposable get() = resolve(LocalGalleryLanguage.current)
}

class Translations(
    override val ru: String,
    override val en: String,
    private val es: String,
    private val fr: String,
    private val de: String,
    private val pt: String,
) : LocalizedString {
    override fun resolve(language: GalleryLanguage): String = when (language) {
        GalleryLanguage.Russian -> ru
        GalleryLanguage.English -> en
        GalleryLanguage.Spanish -> es
        GalleryLanguage.French -> fr
        GalleryLanguage.German -> de
        GalleryLanguage.Portuguese -> pt
    }
}
