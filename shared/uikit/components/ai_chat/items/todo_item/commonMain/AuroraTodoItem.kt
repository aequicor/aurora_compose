package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnitType
import ru.aequicor.getPlatform
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.motion.surfacePress
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import ru.aequicor.uikit.components.ai_chat.TodoItem
import ru.aequicor.uikit.components.ai_chat.TodoStatus
import ru.aequicor.uikit.components.ai_chat.TodoStatusIcon
import ru.aequicor.uikit.motion.strikeThrough
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** A task is informational by default. A host that supplies [onClick] also
 * owns any status change resulting from that action. */
@Composable
fun AuroraTodoItem(
    item: TodoItem,
    modifier: Modifier = Modifier,
    onClick: ((TodoItem) -> Unit)? = null,
) {
    val colors = Aurora.colors
    val state = when (item.status) {
        TodoStatus.Pending -> S.ChatWaiting
        TodoStatus.InProgress -> S.TodoListWorking
        TodoStatus.Completed -> S.Done
        TodoStatus.Cancelled -> S.TodoListCancelled
    }.text
    val progress = item.progress?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
    val action = if (onClick != null) {
        val source = remember { MutableInteractionSource() }
        val shape = Aurora.shapes.small
        val press = if (Aurora.motion.fast.inWholeMilliseconds > 0) Modifier.surfacePress(source) else Modifier
        press.hoverEffect(shape, source, hoverColor = colors.navigationHover)
            .auroraClickable(shape, source) { onClick(item) }
    } else Modifier
    val lineHeight = Aurora.typography.detail.lineHeight
    val iconHeight = with(LocalDensity.current) { if (lineHeight.type == TextUnitType.Sp) lineHeight.toDp() else 20.dp }
    Box(
        modifier.fillMaxWidth().promptResize().testTag("todo-item-${item.id}")
            .semantics {
                stateDescription = state
                if (item.status == TodoStatus.InProgress) {
                    progressBarRangeInfo = if (progress == null) ProgressBarRangeInfo.Indeterminate
                        else ProgressBarRangeInfo(progress, 0f..1f)
                }
            }.then(action)
            .heightIn(min = if (onClick != null && getPlatform().usesTouchLayout) 48.dp else 36.dp)
            .padding(horizontal = 6.dp, vertical = Aurora.spacing.extraSmall),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.heightIn(min = iconHeight), contentAlignment = Alignment.Center) {
                TodoStatusIcon(status = item.status, progress = progress)
            }
            Spacer(Modifier.width(10.dp))
            TodoTitle(item = item, modifier = Modifier.weight(1f).alignByBaseline())
            item.detail?.let { detail ->
                // Keep the trailing note from taking the title's share of the row.
                Text(
                    text = detail,
                    modifier = Modifier.alignByBaseline().padding(start = Aurora.spacing.small).limitDetailWidth(),
                    style = Aurora.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

private fun Modifier.limitDetailWidth() = layout { measurable, constraints ->
    val available = if (constraints.hasBoundedWidth) constraints.copy(
        maxWidth = (constraints.maxWidth * .4f).toInt().coerceAtLeast(constraints.minWidth),
    ) else constraints
    val child = measurable.measure(available)
    layout(child.width, child.height) { child.placeRelative(0, 0) }
}

@Composable
private fun TodoTitle(item: TodoItem, modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val isCompleted = item.status == TodoStatus.Completed
    val isCancelled = item.status == TodoStatus.Cancelled
    val strikeProgress = if (Aurora.motion.normal.inWholeMilliseconds == 0L) {
        if (isCompleted) 1f else 0f
    } else strikeThrough(isCompleted)
    val textColor = when {
        isCompleted -> colors.textSecondary
        isCancelled -> colors.textTertiary
        else -> colors.textPrimary
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = item.title,
        style = Aurora.typography.detail,
        color = textColor,
        onTextLayout = { layout = it },
        modifier = modifier
            .drawWithContent {
                drawContent()
                val lines = layout ?: return@drawWithContent
                if (strikeProgress <= 0.01f) return@drawWithContent
                for (line in 0 until lines.lineCount) {
                    val start = lines.getLineLeft(line)
                    val end = lines.getLineRight(line)
                    val y = (lines.getLineTop(line) + lines.getLineBottom(line)) / 2
                    val rtl = lines.getParagraphDirection(lines.getLineStart(line)) == ResolvedTextDirection.Rtl
                    val from = if (rtl) end else start
                    val to = if (rtl) start else end
                    drawLine(textColor, Offset(from, y), Offset(from + (to - from) * strikeProgress, y),
                        strokeWidth = 1.5.dp.toPx())
                }
            },
    )
}
