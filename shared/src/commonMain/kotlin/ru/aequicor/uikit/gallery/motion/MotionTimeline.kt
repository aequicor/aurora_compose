package ru.aequicor.uikit.gallery.motion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.widestLabel
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

private fun propertyTitle(name: String) = when (name) {
    "reveal" -> AuroraStrings.Reveal
    "tailAlpha" -> AuroraStrings.ThinkingLastLines
    "headReveal" -> AuroraStrings.ThinkingFirstLines
    "handoff" -> AuroraStrings.StageMove
    "titleAlpha" -> AuroraStrings.StageTitleOpacity
    "markerFill" -> AuroraStrings.StageFill
    "nextStage" -> AuroraStrings.StageNext
    "pulse" -> AuroraStrings.StagePulse
    "scale" -> AuroraStrings.Scale
    "arrow" -> AuroraStrings.ChatArrow
    "alpha" -> AuroraStrings.Opacity
    "height" -> AuroraStrings.Height
    "width" -> AuroraStrings.Width
    "y" -> AuroraStrings.YPosition
    "travel" -> AuroraStrings.Offset
    "luminance" -> AuroraStrings.Luminance
    "strike" -> AuroraStrings.Strikethrough
    else -> Label { name }
}

private fun formatValue(name: String, value: Float?): String = when {
    value == null -> "—"
    name == "travel" || name == "y" || name == "height" || name == "width" ->
        "${(value * 100).roundToInt() / 100f} dp"
    else -> "${(value * 1000).roundToInt() / 10f}%"
}

/** Draw the sampled property on the same time axis that drives the frame viewer. */
@Composable
internal fun MotionTimeline(info: Recording, index: Int, transport: PreviewPlayback, seek: (Int) -> Unit) {
    val colors = Aurora.colors
    val channels = remember(info) { info.frames.flatMap { it.properties.keys }.distinct() }
    val channel = transport.property?.takeIf { it in channels } ?: channels.first()
    val values = remember(info, channel) { info.frames.map { it.properties[channel] } }
    val range = remember(values) { values.filterNotNull().let { it.min() to it.max() } }
    val value = formatValue(channel, values[index])
    val time = info.frames[index].ms
    val seekLabel = AuroraStrings.AnimationTime.text
    val unit = AuroraStrings.Milliseconds.text
    val title = propertyTitle(channel).text
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (name in channels) {
                val active = name == channel
                val selector = if (channels.size == 1) Modifier.padding(vertical = 6.dp) else
                    Modifier.testTag("motion-property-$name").semantics { selected = active }
                        .hoverAction(Aurora.shapes.small, if (active) colors.navigationSelected else colors.background) {
                            transport.property = name
                        }.padding(horizontal = 8.dp, vertical = 6.dp)
                val label = propertyTitle(name)
                val style = Aurora.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                Text(label.text, selector.width(label.widestLabel(style)), style = style,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = if (active) colors.primary else colors.textSecondary)
            }
            Spacer(Modifier.weight(1f))
            Text(value, Modifier.testTag("motion-value").widthIn(min = 80.dp).padding(vertical = 6.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End, style = Aurora.typography.code, color = colors.primary)
        }
        val focus = remember { FocusRequester() }
        val onSeek by rememberUpdatedState(seek)
        val inset = 8.dp
        fun scrub(position: Float, width: Int, padding: Float) {
            val fraction = ((position - padding) / (width - 2 * padding).coerceAtLeast(1f)).coerceIn(0f, 1f)
            onSeek(info.nearest(info.duration * fraction))
        }
        Canvas(
            Modifier.fillMaxWidth().height(64.dp).testTag("motion-curve")
                .background(colors.navigationHover, Aurora.shapes.small)
                .keyboardFocusRing(Aurora.shapes.small)
                .semantics {
                    contentDescription = seekLabel
                    stateDescription = "$time $unit, $title $value"
                    progressBarRangeInfo = ProgressBarRangeInfo(time.toFloat(), 0f..info.duration.toFloat())
                    setProgress { target ->
                        seek(info.nearest(target))
                        true
                    }
                }
                .pointerInput(info) {
                    detectTapGestures {
                        focus.requestFocus()
                        scrub(it.x, size.width, inset.toPx())
                    }
                }
                .pointerInput(info) {
                    detectHorizontalDragGestures(onDragStart = { focus.requestFocus() }) { change, _ ->
                        change.consume()
                        scrub(change.position.x, size.width, inset.toPx())
                    }
                }
                .onPreviewKeyEvent {
                    if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (it.key) {
                        Key.DirectionLeft -> seek(index - 1)
                        Key.DirectionRight -> seek(index + 1)
                        Key.MoveHome -> seek(0)
                        Key.MoveEnd -> seek(info.frames.lastIndex)
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                }
                .focusRequester(focus).focusable()
                .padding(horizontal = inset),
        ) {
            val margin = 10.dp.toPx()
            val bottom = size.height - margin
            val span = range.second - range.first
            fun x(ms: Int) = size.width * ms / info.duration
            fun y(v: Float) = if (span == 0f) center.y
                else bottom - (v - range.first) / span * (bottom - margin)
            val grid = colors.primary.copy(alpha = .10f)
            for (tick in 0..8) {
                val px = size.width * tick / 8
                drawLine(grid, Offset(px, margin), Offset(px, bottom))
            }
            for (py in listOf(margin, center.y, bottom)) {
                drawLine(grid, Offset(0f, py), Offset(size.width, py))
            }
            // Missing measurements at either end or within a recording are gaps.
            val line = Path()
            val area = Path()
            values.forEachIndexed { i, sample ->
                if (sample == null) return@forEachIndexed
                val px = x(info.frames[i].ms)
                val py = y(sample)
                if (values.getOrNull(i - 1) == null) {
                    line.moveTo(px, py)
                    area.moveTo(px, bottom)
                } else line.lineTo(px, py)
                area.lineTo(px, py)
                if (values.getOrNull(i + 1) == null) {
                    area.lineTo(px, bottom)
                    area.close()
                }
            }
            drawPath(area, colors.primary.copy(alpha = .08f))
            drawPath(line, colors.primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (i in info.keyframes) values[i]?.let { sample ->
                val point = Offset(x(info.frames[i].ms), y(sample))
                drawCircle(colors.primary, 3.dp.toPx(), point)
                drawCircle(colors.background, 1.5.dp.toPx(), point)
            }
            val cursor = x(time)
            drawLine(colors.primary, Offset(cursor, 3.dp.toPx()), Offset(cursor, size.height - 3.dp.toPx()), 1.5.dp.toPx())
            values[index]?.let {
                drawCircle(colors.background, 6.dp.toPx(), Offset(cursor, y(it)))
                drawCircle(colors.primary, 4.dp.toPx(), Offset(cursor, y(it)))
            }
        }
    }
}
