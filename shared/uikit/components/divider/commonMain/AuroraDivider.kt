package ru.aequicor.uikit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth

/** A decorative rule. Only its optional caption contributes to the semantics tree. */
@Composable
fun AuroraDivider(
    label: String = "",
    modifier: Modifier = Modifier,
    dashed: Boolean = false,
) {
    val colors = Aurora.colors
    val gap = Aurora.spacing.small
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)) {
            val line: @Composable () -> Unit = {
                Canvas(Modifier.weight(1f).height(AuroraDepth.hairline)) {
                    val pattern = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null
                    drawLine(colors.border, Offset(0f, center.y), Offset(size.width, center.y), size.height,
                        pathEffect = pattern)
                }
            }
            line()
            if (label.isNotBlank()) {
                AuroraText(label, Modifier.widthIn(max = this@BoxWithConstraints.maxWidth * .7f),
                    style = Aurora.typography.caption.copy(color = colors.textSecondary))
                line()
            }
        }
    }
}
