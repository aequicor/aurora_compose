package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.WorkStepContent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.ChatDisclosureMotion
import ru.aequicor.uikit.motion.MessageReveal
import ru.aequicor.uikit.motion.WorkArrival
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

internal val WorkStatus.label: S get() = when (this) {
    WorkStatus.Completed -> S.ChatDone
    WorkStatus.Running -> S.ChatToolRunning
    WorkStatus.Stopped -> S.ChatToolStopped
    WorkStatus.Failed -> S.ChatStatusError
    WorkStatus.Waiting -> S.ChatWaiting
}

@Composable
internal fun countLabel(count: Int, one: S, few: S, many: S): String {
    val word = when (LocalGalleryLanguage.current) {
        GalleryLanguage.Russian -> when {
            count % 100 in 11..14 -> many
            count % 10 == 1 -> one
            count % 10 in 2..4 -> few
            else -> many
        }
        else -> if (count == 1) one else many
    }
    return "$count ${word.text}"
}

@Composable
@AuroraInternalApi
fun workTitle(count: Int) = S.ChatHistory.text + " · " +
    countLabel(count, S.ChatStepOne, S.ChatStepFew, S.ChatStepMany)

@Composable
internal fun WorkHeader(
    message: AgentMessage, expanded: Boolean, title: String, toggle: () -> Unit,
    controls: MutableInteractionSource, reveal: MessageReveal, animation: ChatDisclosureMotion,
    selection: SelectionState, region: MessageRegion, modifier: Modifier,
    // Floating transcript headings use the same glyph advances as preferredWorkWidth.
    titleStyle: TextStyle = Aurora.typography.bodySmall.copy(platformStyle = null),
) {
    val colors = Aurora.colors
    val label = if (expanded) S.Expanded.text else S.Collapsed.text
    val hovered by controls.collectIsHoveredAsState()
    val tint = if (hovered || selection.selectedTexts.isNotEmpty()) colors.chatWorkHover else colors.chatWorkSurface
    val shape = Aurora.shapes.large.let {
        if (it is CornerBasedShape) it.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)) else it
    }
    val action = if (reveal.interactive) Modifier.testTag("toggle-work-${message.id}")
        .semantics { stateDescription = label }
        .selectableDisclosure(shape, controls, selection, toggle)
    else Modifier.clearAndSetSemantics { }
    Row(modifier.fillMaxWidth().heightIn(min = if (getPlatform().usesTouchLayout) 44.dp else 32.dp)
        .graphicsLayer { alpha = reveal.opacity }
        .messageSurface(shape, tint, colors.border).clip(shape)
        .then(action)
        .padding(horizontal = Aurora.spacing.small, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        Icon(TranscriptIcons.Expand, null, Modifier.size(16.dp)
            .graphicsLayer {
                scaleX = animation.scale
                scaleY = animation.scale
                rotationZ = animation.arrowAngle
            }, tint = colors.chatTool)
        val style = titleStyle.copy(color = colors.chatTool)
        if (reveal.interactive && !getPlatform().usesTouchLayout) {
            SelectionContainer(state = selection) {
                BasicText(title, Modifier.onGloballyPositioned { region.textCoordinates = it },
                    onTextLayout = { region.textLayout = it }, style = style)
            }
        } else BasicText(title, style = style)
    }
}

/** Fit the history to its content, using the same 13 dp timeline axis for tools and stages. */
@Composable
internal fun preferredWorkWidth(message: AgentMessage, title: String, expanded: Boolean): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val typography = Aurora.typography
    val type = messageStyle()
    val min = measurer.measure(title, typography.bodySmall).size.width
    return with(density) {
        var preferred = min.toDp() + 40.dp
        if (expanded) {
            for (step in message.steps) {
                preferred = maxOf(preferred, measurer.measure(step.title, type).size.width.toDp() + 132.dp)
                step.summary?.let {
                    preferred = maxOf(preferred, measurer.measure(it, type).size.width.toDp() + 42.dp)
                }
                for (event in step.events) {
                    preferred = maxOf(preferred, measurer.measure(event.title, typography.label).size.width.toDp() + 128.dp)
                }
            }
            if (message.steps.any { it.events.isNotEmpty() }) preferred = maxOf(preferred, 440.dp)
        }
        preferred
    }
}

@Composable
internal fun WorkHistory(
    message: AgentMessage, ui: ChatUi, disclosure: WorkDisclosure, collapse: ChatOption?,
    verticalInset: Dp = Aurora.spacing.small,
) {
    val live = LocalLiveToolOutput.current
    val touch = getPlatform().usesTouchLayout
    val space = Aurora.spacing
    val area = rememberMessageRegion(MessageTarget(MessagePart.History))
    Column(Modifier.fillMaxWidth().testTag("work-${message.id}")
        .messageRegion(area, workTitle(message.steps.size), fold = collapse)
        .padding(vertical = verticalInset, horizontal = space.medium)) {
        if (!message.interim.isNullOrBlank()) {
            ActivityStream(message, ui, Modifier.padding(bottom = space.small))
        }
        message.steps.forEachIndexed { index, step ->
            key(step.id) {
                val choice = disclosure.steps[step.id]
                WorkStepContent(
                    step = step, expanded = choice ?: (step.status == WorkStatus.Running),
                    onExpandedChange = { expanded ->
                        disclosure.steps[step.id] = expanded
                        ui.disclosureChanged(message.id, expanded, step.id)
                    }, manual = choice != null,
                    eventExpanded = { disclosure.expanded(step.id, it, live) },
                    onEventChange = { id, open ->
                        disclosure.events[step.id to id] = open
                        ui.disclosureChanged(message.id, open, step.id, id)
                    },
                    ui = ui, before = index > 0, after = index < message.steps.lastIndex,
                    standalone = step.standalone(touch), running = message.status == ReplyStatus.Running,
                )
            }
        }
    }
}

@Composable
internal fun Modifier.workLine(entrance: WorkArrival? = null): Modifier {
    val track = Aurora.colors.chatTimeline
    val axis = if (getPlatform().usesTouchLayout) 20.dp else 5.dp
    return fillMaxWidth().drawBehind {
        val length = size.height * (entrance?.gap ?: 1f)
        drawLine(track, Offset(axis.toPx(), 0f), Offset(axis.toPx(), length), 1.dp.toPx())
    }
}

@Composable
internal fun Modifier.workMarker(
    status: WorkStatus, event: Boolean, before: Boolean, after: Boolean, firstLine: TextUnit? = null,
    entrance: WorkArrival? = null, next: WorkArrival? = null,
    titleCenter: ((Int) -> Float)? = null,
): Modifier {
    val colors = Aurora.colors
    val touch = getPlatform().usesTouchLayout
    val ink = when (status) {
        WorkStatus.Completed -> if (event) colors.chatToolMarker else colors.chatStep
        WorkStatus.Running -> colors.primary
        WorkStatus.Failed -> colors.danger
        else -> colors.chatMetadata
    }
    return drawBehind {
        // The reasoning preview sits below the title. Its extra line must not
        // move the marker off the title baseline when the details open.
        val centerY = when {
            titleCenter != null -> titleCenter(size.height.toInt())
            !event || touch -> size.height / 2f
            firstLine != null -> firstLine.toPx() / 2f
            else -> minOf(size.height / 2f, 12.dp.toPx())
        }
        val center = Offset((if (touch) 20.dp else 5.dp).toPx(), centerY)
        val radius = if (!event && status == WorkStatus.Running) 5.dp.toPx() else 4.dp.toPx()
        val lead = entrance?.marker ?: 1f
        if (before) drawLine(colors.chatTimeline, Offset(center.x, 0f),
            Offset(center.x, (center.y - radius) * lead), 1.dp.toPx())
        if (lead < 1f) return@drawBehind
        if (after) {
            val start = center.y + radius
            val end = start + (size.height - start) * (next?.tail ?: 1f)
            drawLine(colors.chatTimeline, Offset(center.x, start), Offset(center.x, end), 1.dp.toPx())
        }
        if (!event && status == WorkStatus.Completed) drawCircle(ink, radius, center)
        else {
            val stroke = (if (event) 1.5.dp else 2.dp).toPx()
            drawCircle(ink, radius - stroke / 2, center, style = Stroke(stroke))
        }
    }
}
