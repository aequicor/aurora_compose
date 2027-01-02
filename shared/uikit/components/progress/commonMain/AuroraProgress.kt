package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.theme.Aurora

/** A fraction in 0..1. Null means that the total is not yet known. */
@Composable
fun AuroraProgress(
    label: String,
    progress: Float?,
    modifier: Modifier = Modifier,
    showPercentage: Boolean = true,
) {
    val value = progress?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
    val colors = Aurora.colors
    val position by if (value == null) ControlMotion.progress() else ControlMotion.timer(value)
    val range = if (value == null) Modifier.progressSemantics() else Modifier.progressSemantics(value)
    Column(
        modifier.then(range).semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        if (label.isNotBlank() || (value != null && showPercentage)) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                AuroraText(label, Modifier.weight(1f), style = Aurora.typography.label)
                if (showPercentage) {
                    val percentage = value?.let { "${(it * 100).roundToInt()}%" } ?: "…"
                    AuroraText(percentage, style = Aurora.typography.label.copy(color = colors.textSecondary))
                }
            }
        }
        Spacer(Modifier.fillMaxWidth().height(6.dp).clip(Aurora.shapes.pill)
            .background(colors.surfaceInset).drawBehind {
                val width = if (value == null) size.width * .32f else size.width * position
                val offset = if (value == null) (size.width - width) * position else 0f
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - offset - width else offset
                drawRoundRect(colors.primary, Offset(start, 0f), Size(width, size.height),
                    CornerRadius(minOf(size.height, width) / 2f))
            })
    }
}
