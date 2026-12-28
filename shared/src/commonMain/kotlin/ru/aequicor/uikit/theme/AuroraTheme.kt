package ru.aequicor.uikit.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import aurora_compose.shared.generated.resources.Res
import aurora_compose.shared.generated.resources.golos_text
import org.jetbrains.compose.resources.Font
import ru.aequicor.getPlatform
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraShapes
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraTypography
import ru.aequicor.uikit.tokens.auroraDarkColors
import ru.aequicor.uikit.tokens.auroraLightColors

val LocalAuroraColors = staticCompositionLocalOf { auroraLightColors() }
val LocalAuroraTypography = staticCompositionLocalOf {
    AuroraTypography.heartbeat(FontFamily.SansSerif, getPlatform().usesTouchLayout)
}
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
        ThemeMode.AuroraLight -> auroraLightColors()
        ThemeMode.AuroraDark -> auroraDarkColors()
    }
    val golos = golosText()
    val typography = remember(golos) { AuroraTypography.heartbeat(golos, getPlatform().usesTouchLayout) }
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
private fun golosText(): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            Res.font.golos_text,
            weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)
