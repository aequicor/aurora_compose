package ru.aequicor.uikit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.i18n.controls.AuroraStrings as S
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.AlertTransition
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences

/** Inline feedback, with an optional dismiss request. Visibility belongs to the parent. */
@Composable
fun AuroraAlert(
    label: String,
    message: String,
    modifier: Modifier = Modifier,
    tone: AuroraStatusTone = AuroraStatusTone.Info,
    visible: Boolean = true,
    onDismiss: (() -> Unit)? = null,
) {
    val urgent = tone == AuroraStatusTone.Warning || tone == AuroraStatusTone.Error
    val touch = LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout
    val status = when (tone) {
        AuroraStatusTone.Success -> S.Success
        AuroraStatusTone.Warning -> S.Warning
        AuroraStatusTone.Error -> S.Error
        AuroraStatusTone.Info -> S.Info
    }.text
    val ink by ControlMotion.tint(tone.ink(Aurora.colors))
    val space = Aurora.spacing
    val surface = ink.copy(alpha = .10f).compositeOver(Aurora.colors.surface)
    AlertTransition(visible, modifier, surface) {
        Row(
            Modifier.fillMaxWidth().smoothContentSize().padding(space.medium),
            horizontalArrangement = Arrangement.spacedBy(space.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(18.dp)) {
                val stroke = 1.7.dp.toPx()
                val unit = size.width / 18f
                fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
                fun line(a: Int, b: Int, c: Int, d: Int) =
                    drawLine(ink, point(a, b), point(c, d), stroke, StrokeCap.Round)
                drawCircle(ink, 8 * unit, style = Stroke(stroke))
                when (tone) {
                    AuroraStatusTone.Success -> {
                        line(5, 9, 8, 12)
                        line(8, 12, 13, 6)
                    }
                    AuroraStatusTone.Error -> {
                        line(6, 6, 12, 12)
                        line(12, 6, 6, 12)
                    }
                    AuroraStatusTone.Warning -> {
                        line(9, 5, 9, 10)
                        drawCircle(ink, unit, point(9, 13))
                    }
                    AuroraStatusTone.Info -> {
                        drawCircle(ink, unit, point(9, 5))
                        line(9, 8, 9, 13)
                    }
                }
            }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {
                liveRegion = if (urgent) LiveRegionMode.Assertive else LiveRegionMode.Polite
                stateDescription = status
            }, verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                AuroraText(label, style = Aurora.typography.label)
                if (message.isNotBlank()) AuroraText(message, style = Aurora.typography.bodySmall)
            }
            if (onDismiss != null) AuroraIconButton(AuroraIcons.Close, S.FeedbackDismiss.text,
                { if (visible) onDismiss() }, Modifier.size(if (touch) 48.dp else 32.dp))
        }
    }
}
