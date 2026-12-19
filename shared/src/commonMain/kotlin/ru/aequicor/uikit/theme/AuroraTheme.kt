package ru.aequicor.uikit.theme

import androidx.compose.runtime.remember
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import aurora_compose.shared.generated.resources.Res
import aurora_compose.shared.generated.resources.inter_medium
import aurora_compose.shared.generated.resources.inter_regular
import aurora_compose.shared.generated.resources.inter_semibold
import aurora_compose.shared.generated.resources.jetbrains_mono_medium
import aurora_compose.shared.generated.resources.jetbrains_mono_regular
import aurora_compose.shared.generated.resources.plus_jakarta_sans_medium
import aurora_compose.shared.generated.resources.plus_jakarta_sans_semibold
import org.jetbrains.compose.resources.Font
import ru.aequicor.uikit.tokens.AuroraFonts
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraShapes
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraTypography
import ru.aequicor.uikit.tokens.auroraColors
import ru.aequicor.uikit.tokens.darkColors
import ru.aequicor.uikit.tokens.lightColors

val LocalAuroraColors = staticCompositionLocalOf { darkColors() }
val LocalAuroraTypography = staticCompositionLocalOf { AuroraTypography.default() }
val LocalAuroraSpacing = staticCompositionLocalOf { AuroraSpacing() }
val LocalAuroraShapes = staticCompositionLocalOf { AuroraShapes() }
val LocalAuroraMotion = staticCompositionLocalOf { AuroraMotion() }

object Aurora {
    val colors: AuroraColors
        @Composable @ReadOnlyComposable get() = LocalAuroraColors.current

    val typography: AuroraTypography
        @Composable @ReadOnlyComposable get() = LocalAuroraTypography.current

    val spacing: AuroraSpacing
        @Composable @ReadOnlyComposable get() = LocalAuroraSpacing.current

    val shapes: AuroraShapes
        @Composable @ReadOnlyComposable get() = LocalAuroraShapes.current

    val motion: AuroraMotion
        @Composable @ReadOnlyComposable get() = LocalAuroraMotion.current
}

@Composable
fun AuroraTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val colors = when (themeMode) {
        ThemeMode.Light -> lightColors()
        ThemeMode.Dark -> darkColors()
        ThemeMode.Aurora -> auroraColors()
    }
    val fonts = auroraFonts()
    val typography = remember(fonts) { AuroraTypography.default(fonts) }
    CompositionLocalProvider(
        LocalAuroraColors provides colors,
        LocalAuroraTypography provides typography,
        LocalAuroraSpacing provides AuroraSpacing(),
        LocalAuroraShapes provides AuroraShapes(),
        LocalAuroraMotion provides AuroraMotion(),
        LocalContentColor provides colors.textPrimary,
        LocalTextStyle provides typography.body,
    ) {
        content()
    }
}

@Composable
private fun auroraFonts(): AuroraFonts {
    val sans = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    val display = FontFamily(
        Font(Res.font.plus_jakarta_sans_medium, FontWeight.Medium),
        Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    )
    val mono = FontFamily(
        Font(Res.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(Res.font.jetbrains_mono_medium, FontWeight.Medium),
    )
    return remember(sans, display, mono) {
        AuroraFonts(sans = sans, display = display, mono = mono)
    }
}
