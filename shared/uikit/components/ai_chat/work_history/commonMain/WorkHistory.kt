package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.WorkStepContent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
import ru.aequicor.uikit.motion.LocalStageHeader
import ru.aequicor.uikit.motion.StageEntrance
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
internal fun AgentMessage.historyTitle() = if (workSteps.isEmpty()) S.ChatHistory.text else workTitle(workSteps.size)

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
            // A second mouse down selects a word before the gesture becomes a click or drag.
            // selectableDisclosure cancels the press on drag, restoring the normal highlight.
            val pressed by controls.collectIsPressedAsState()
            val normal = LocalTextSelectionColors.current
            val highlight = if (pressed) TextSelectionColors(normal.handleColor, Color.Transparent) else normal
            CompositionLocalProvider(LocalTextSelectionColors provides highlight) {
                SelectionContainer(state = selection) {
                    BasicText(title, Modifier.onGloballyPositioned { region.textCoordinates = it },
                        onTextLayout = { region.textLayout = it }, style = style)
                }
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
            for (step in message.workSteps) {
                preferred = maxOf(preferred, measurer.measure(step.title, type).size.width.toDp() + 132.dp)
                step.summary?.let {
                    preferred = maxOf(preferred, measurer.measure(it, type).size.width.toDp() + 42.dp)
                }
                for (event in step.events) {
                    preferred = maxOf(preferred, measurer.measure(event.title, typography.label).size.width.toDp() + 128.dp)
                }
            }
            if (!message.interim.isNullOrBlank() || message.workSteps.any { it.events.isNotEmpty() }) {
                preferred = maxOf(preferred, 440.dp)
            }
        }
        preferred
    }
}

@Composable
internal fun WorkHistory(
    message: AgentMessage, ui: ChatUi, disclosure: WorkDisclosure, collapse: ChatOption?,
) {
    val live = LocalLiveToolOutput.current
    val touch = getPlatform().usesTouchLayout
    val space = Aurora.spacing
    val area = rememberMessageRegion(MessageTarget(MessagePart.History))
    Column(Modifier.fillMaxWidth().testTag("work-${message.id}")
        .messageRegion(area, message.historyTitle(), fold = collapse)
        .padding(vertical = space.small, horizontal = space.medium)) {
        if (!message.interim.isNullOrBlank()) {
            ActivityStream(message, ui, if (message.workSteps.isEmpty()) Modifier else Modifier.padding(bottom = space.small))
        }
        val initialCount = remember(message.id) { message.workSteps.size }
        message.workSteps.forEachIndexed { index, step ->
            key(step.id) {
                val choice = disclosure.steps[step.id]
                val body = @Composable {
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
                        ui = ui, before = index > 0, after = index < message.workSteps.lastIndex,
                        standalone = step.standalone(touch, first = index == 0), running = message.status == ReplyStatus.Running,
                        firstInHistory = index == 0,
                    )
                }
                if (index == 0) body()
                else StageEntrance(!touch && index >= initialCount && message.status == ReplyStatus.Running, body)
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

internal enum class WorkMarker { Request, Stage, Standalone, Call }

@Composable
internal fun Modifier.workMarker(
    status: WorkStatus, marker: WorkMarker, before: Boolean, after: Boolean,
    entrance: WorkArrival? = null, next: WorkArrival? = null,
    titleCenter: (Int) -> Float,
): Modifier {
    val colors = Aurora.colors
    val touch = getPlatform().usesTouchLayout
    val standalone = marker == WorkMarker.Standalone
    val call = marker == WorkMarker.Call
    val ink = when {
        marker == WorkMarker.Request -> colors.chatQuoteReplyAccent
        status == WorkStatus.Failed -> colors.danger
        status == WorkStatus.Running -> if (standalone) colors.chatStep else colors.primary
        status != WorkStatus.Completed -> colors.chatMetadata
        !call -> colors.chatStep
        before -> lerp(colors.chatToolMarker, colors.chatStep, .1f)
        else -> colors.chatToolMarker
    }
    val header = LocalStageHeader.current
    val nestedInk = lerp(colors.chatToolMarker, colors.chatStep, .1f)
    val filled = standalone || marker == WorkMarker.Stage && status == WorkStatus.Completed
    val active = marker == WorkMarker.Request || marker == WorkMarker.Stage && status == WorkStatus.Running
    return drawBehind {
        // The reasoning preview sits below the title. Its extra line must not
        // move the marker off the title baseline when the details open.
        val center = Offset((if (touch) 20.dp else 5.dp).toPx(), titleCenter(size.height.toInt()))
        val radius = (if (active) 5.dp else 4.dp).toPx()
        val lead = entrance?.marker ?: 1f
        val fill = header?.markerFill ?: if (standalone) 1f else 0f
        if (before || standalone && fill < 1f) drawLine(colors.chatTimeline, Offset(center.x, 0f),
            Offset(center.x, (center.y - radius) * lead), 1.dp.toPx())
        if (lead < 1f) return@drawBehind
        if (after) {
            val start = center.y + radius
            val end = start + (size.height - start) * (next?.tail ?: 1f)
            drawLine(colors.chatTimeline, Offset(center.x, start), Offset(center.x, end), 1.dp.toPx())
        }
        if (standalone && fill < 1f) {
            val stroke = 1.5.dp.toPx() + (radius - 1.5.dp.toPx()) * fill
            drawCircle(colors.surface, radius, center)
            drawCircle(lerp(nestedInk, ink, fill), radius - stroke / 2, center, style = Stroke(stroke))
        } else if (filled) drawCircle(ink, radius, center)
        else {
            drawCircle(colors.surface, radius, center)
            val stroke = (if (call) 1.5.dp else 2.dp).toPx()
            drawCircle(ink, radius - stroke / 2, center, style = Stroke(stroke))
        }
    }
}
