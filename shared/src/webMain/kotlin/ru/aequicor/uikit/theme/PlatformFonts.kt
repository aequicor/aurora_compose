package ru.aequicor.uikit.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import aurora_compose.shared.generated.resources.Res
import aurora_compose.shared.generated.resources.aurora_screen
import aurora_compose.shared.generated.resources.aurora_screen_mono
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.MissingResourceException
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment

private val LocalScreenFonts = staticCompositionLocalOf { emptyMap<FontResource, ByteArray>() }

/**
 * Resolve both variable faces while the startup indicator is still visible.
 * Other Compose hosts and slow connections can still use normal resource loading.
 */
suspend fun preloadAuroraFonts(): ProvidedValue<*> {
    val environment = getSystemResourceEnvironment()
    val fonts = withTimeoutOrNull(5_000) {
        listOf(Res.font.aurora_screen, Res.font.aurora_screen_mono).map { resource ->
            async {
                try {
                    resource to getFontResourceBytes(environment, resource)
                } catch (_: MissingResourceException) {
                    null
                }
            }
        }.awaitAll().filterNotNull().toMap()
    }
    return LocalScreenFonts provides fonts.orEmpty()
}

@Composable
internal actual fun platformFonts(dark: Boolean): PlatformFonts {
    // Grade adjusts the outline while preserving advances, kerning and caret positions.
    // Light glyphs on a dark surface already have more coverage in Skia.
    val grade = when {
        dark -> 35
        LocalDensity.current.density >= 1.5f -> 100
        else -> 120
    }
    return PlatformFonts(
        fields = screenFont("Aurora Screen", Res.font.aurora_screen, grade, 400, 500, 600),
        mono = screenFont("Aurora Screen Mono", Res.font.aurora_screen_mono, grade, 400, 500),
        rasterization = webTextStyle,
    )
}

@Composable
private fun screenFont(name: String, resource: FontResource, grade: Int, vararg weights: Int): FontFamily {
    val bytes = LocalScreenFonts.current[resource]
    return FontFamily(weights.map { weight ->
        val axes = FontVariation.Settings(FontVariation.weight(weight), FontVariation.grade(grade))
        if (bytes != null) {
            Font(name, bytes, FontWeight(weight), variationSettings = axes)
        } else {
            Font(resource, FontWeight(weight), variationSettings = axes)
        }
    })
}

// The text backend becomes available inside ComposeViewport, after font preloading.
// Fit horizontal strokes to device rows while keeping fractional glyph advances.
// Stronger grid fitting rounds advances and disturbs spacing, especially in code.
@OptIn(ExperimentalTextApi::class)
private val webTextStyle by lazy {
    PlatformTextStyle(
        spanStyle = null,
        paragraphStyle = PlatformParagraphStyle(
            FontRasterizationSettings(
                smoothing = FontSmoothing.AntiAlias,
                hinting = FontHinting.Slight,
                subpixelPositioning = true,
                autoHintingForced = false,
            ),
        ),
    )
}
