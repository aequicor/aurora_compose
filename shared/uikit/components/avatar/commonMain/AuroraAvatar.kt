package ru.aequicor.uikit.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.theme.Aurora

/** Callers provide an already loaded portrait, or null while it is unavailable. */
@Composable
fun AuroraAvatar(
    label: String,
    modifier: Modifier = Modifier,
    image: Painter? = null,
    size: Dp = 40.dp,
) {
    require(size.value.isFinite() && size > 0.dp)
    val colors = Aurora.colors
    val accent = when (label.hashCode().and(Int.MAX_VALUE) % 4) {
        0 -> colors.info
        1 -> colors.primary
        2 -> colors.warning
        else -> colors.brandViolet
    }
    val fill = accent.copy(alpha = if (colors.isDark) .32f else .16f).compositeOver(colors.surface)
    val initials = remember(label) {
        val words = label.split(' ', '\t', '\n').filter(String::isNotBlank)
        val parts = if (words.size < 2) words else listOf(words.first(), words.last())
        parts.joinToString("") { it.take(if (it.first().isHighSurrogate()) 2 else 1) }.uppercase()
    }
    val diameter by ControlMotion.thumb(size)
    Box(modifier.size(diameter).clip(CircleShape).background(fill)
        .clearAndSetSemantics {
            role = Role.Image
            if (label.isNotBlank()) contentDescription = label
        }, contentAlignment = Alignment.Center) {
        when {
            image != null -> Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            initials.isEmpty() -> Icon(AuroraIcons.User, null, Modifier.fillMaxSize(.55f), tint = colors.textPrimary)
            else -> AuroraText(initials, Modifier.padding(3.dp), maxLines = 1,
                style = Aurora.typography.label.copy(color = colors.textPrimary),
                autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = (diameter.value * .38f).coerceAtLeast(7f).sp))
        }
    }
}
