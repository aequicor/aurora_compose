package ru.aequicor.uikit.theme

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import ru.aequicor.aurora.core.resources.Res
import ru.aequicor.aurora.core.resources.golos_text
import ru.aequicor.aurora.core.resources.inter_medium
import ru.aequicor.aurora.core.resources.inter_regular
import ru.aequicor.aurora.core.resources.inter_semibold
import ru.aequicor.aurora.core.resources.jetbrains_mono_regular
import org.jetbrains.compose.resources.Font
import ru.aequicor.getPlatform
import ru.aequicor.uikit.primitives.AuroraIndication
import ru.aequicor.uikit.primitives.FocusNavigation
import ru.aequicor.uikit.primitives.LocalFocusNavigation
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.AuroraFocus
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraShapes
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraTypography
import ru.aequicor.uikit.tokens.auroraDarkColors
import ru.aequicor.uikit.tokens.auroraLightColors
import ru.aequicor.uikit.tokens.auroraMonochromeDarkColors
import ru.aequicor.uikit.tokens.auroraMonochromeLightColors

val LocalAuroraColors = staticCompositionLocalOf { auroraLightColors() }
val LocalAuroraPalette = staticCompositionLocalOf { AuroraPalette.Classic }
val LocalAuroraTypography = staticCompositionLocalOf {
    AuroraTypography.heartbeat(FontFamily.SansSerif, getPlatform().usesTouchLayout)
}
@AuroraInternalApi
val LocalWorkTextStyle = staticCompositionLocalOf<PlatformTextStyle?> { null }
val LocalAuroraSpacing = staticCompositionLocalOf { AuroraSpacing() }
val LocalAuroraShapes = staticCompositionLocalOf { AuroraShapes() }
val LocalAuroraFocus = staticCompositionLocalOf { AuroraFocus() }
val LocalAuroraMotion = staticCompositionLocalOf { AuroraMotion() }

object Aurora {
    val palette: AuroraPalette
        @Composable @ReadOnlyComposable get() = LocalAuroraPalette.current

    val colors: AuroraColors
        @Composable @ReadOnlyComposable get() = LocalAuroraColors.current

    val typography: AuroraTypography
        @Composable @ReadOnlyComposable get() = LocalAuroraTypography.current

    val spacing: AuroraSpacing
        @Composable @ReadOnlyComposable get() = LocalAuroraSpacing.current

    val shapes: AuroraShapes
        @Composable @ReadOnlyComposable get() = LocalAuroraShapes.current

    val focus: AuroraFocus
        @Composable @ReadOnlyComposable get() = LocalAuroraFocus.current

    val motion: AuroraMotion
        @Composable @ReadOnlyComposable get() = LocalAuroraMotion.current
}

@Composable
fun AuroraTheme(
    themeMode: ThemeMode,
    focus: AuroraFocus = LocalAuroraFocus.current,
    motion: AuroraMotion = LocalAuroraMotion.current,
    shapes: AuroraShapes = LocalAuroraShapes.current,
    spacing: AuroraSpacing = LocalAuroraSpacing.current,
    palette: AuroraPalette = LocalAuroraPalette.current,
    content: @Composable () -> Unit,
) {
    val preferences = LocalAuroraPreferences.current
    val colors = remember(palette, themeMode, preferences.highContrast) {
        preferences.resolve(when (palette) {
            AuroraPalette.Classic -> if (themeMode.isDark) auroraDarkColors() else auroraLightColors()
            AuroraPalette.Monochrome -> if (themeMode.isDark) auroraMonochromeDarkColors() else auroraMonochromeLightColors()
        })
    }
    val platform = remember { getPlatform() }
    val fonts = platformFonts(themeMode.isDark)
    val uiFont = preferences.contentFont ?: if (platform.isWeb) fonts.fields else golosText()
    val typography = remember(uiFont, fonts, preferences) {
        val base = if (platform.isWeb) {
            AuroraTypography.browser(uiFont, fonts.mono, fonts.rasterization)
        } else {
            AuroraTypography.heartbeat(uiFont, preferences.touchLayout ?: platform.usesTouchLayout, fonts.rasterization)
        }
        preferences.resolve(base.copy(
            fieldText = base.body.copy(fontFamily = fonts.fields, fontSize = 16.sp, lineHeight = 24.sp,
                letterSpacing = fonts.fieldTextSpacing),
            fieldLabel = base.label.copy(fontFamily = fonts.fields, fontSize = 14.sp, lineHeight = 20.sp,
                letterSpacing = fonts.fieldLabelSpacing, fontWeight = FontWeight(550)),
            fieldHeading = base.titleMedium.copy(fontFamily = fonts.fields, fontSize = 16.sp, lineHeight = 22.sp,
                letterSpacing = (-0.55).sp, fontWeight = FontWeight.SemiBold),
            fieldNumber = base.body.copy(fontFamily = fonts.mono, fontSize = 12.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.Normal, fontFeatureSettings = "zero"),
        ))
    }
    val parent = LocalFocusNavigation.current
    val navigation = parent ?: remember { FocusNavigation() }
    CompositionLocalProvider(
        LocalFocusNavigation provides navigation,
        LocalAuroraFocus provides focus,
        LocalIndication provides remember { AuroraIndication() },
        LocalAuroraPalette provides palette,
        LocalTextSelectionColors provides TextSelectionColors(colors.info, colors.info.copy(alpha = .25f)),
        LocalAuroraColors provides colors,
        LocalAuroraTypography provides typography,
        LocalWorkTextStyle provides fonts.workRasterization,
        LocalAuroraSpacing provides spacing,
        LocalAuroraShapes provides shapes,
        LocalAuroraMotion provides remember(motion, preferences.reduceMotion) { preferences.resolve(motion) },
        LocalContentColor provides colors.textPrimary,
        LocalTextStyle provides typography.body,
    ) {
        // Observe the originating event once, even when Tab moves across nested themes.
        if (parent == null) {
            Box(navigation.observer, propagateMinConstraints = true) { content() }
        } else content()
    }
}

internal data class PlatformFonts(
    val fields: FontFamily,
    val mono: FontFamily,
    val rasterization: PlatformTextStyle?,
    val workRasterization: PlatformTextStyle? = rasterization,
    val fieldTextSpacing: TextUnit = 0.sp,
    val fieldLabelSpacing: TextUnit = 0.sp,
)

@Composable
internal expect fun platformFonts(dark: Boolean): PlatformFonts

@Composable
internal fun nativeFonts(
    systemFields: FontFamily? = null,
    rasterization: PlatformTextStyle? = null,
) = PlatformFonts(
    fields = systemFields ?: FontFamily(
        Font(Res.font.inter_regular),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    ),
    mono = FontFamily(Font(Res.font.jetbrains_mono_regular)),
    rasterization = rasterization,
)

@Composable
private fun golosText(): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            Res.font.golos_text,
            weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)
