package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.GalleryLanguage

/** Reserve the widest translation at the current font scale before the first language change. */
@Composable
internal fun Label.widestLabel(style: TextStyle = Aurora.typography.label): Dp {
    val measurer = rememberTextMeasurer()
    val pixels = GalleryLanguage.entries.maxOf { language ->
        measurer.measure(resolve(language), style, softWrap = false).size.width
    }
    return with(LocalDensity.current) { pixels.toDp() }
}

/** A wrapped title should not push the whole workbench down when the locale changes. */
@Composable
internal fun Label.tallestLabel(style: TextStyle, width: Dp): Dp {
    val density = LocalDensity.current
    val constraints = Constraints(maxWidth = with(density) { width.roundToPx() })
    val measurer = rememberTextMeasurer()
    val pixels = GalleryLanguage.entries.maxOf { language ->
        measurer.measure(resolve(language), style, constraints = constraints).size.height
    }
    return with(density) { pixels.toDp() }
}
