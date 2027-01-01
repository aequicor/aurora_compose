package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalWorkTextStyle
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** A single stage always retains its title, even for one tool call without a summary. */
@Composable
fun AuroraWorkStep(
    step: WorkStep,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    key(step.id) {
        val state = remember { AgentChatState("work-step") }
        val ui = rememberStandaloneChatUi(state, onAction, services)
        var manual by remember { mutableStateOf<Boolean?>(null) }
        val events = remember { mutableStateMapOf<String, Boolean>() }
        val running = step.status == WorkStatus.Running
        Box(modifier.fillMaxWidth().testTag("work-step-view")) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Aurora.spacing.medium, vertical = Aurora.spacing.small)) {
                WorkStepContent(
                    step = step, expanded = expanded ?: manual ?: running,
                    onExpandedChange = {
                        if (expanded == null) manual = it
                        onExpandedChange?.invoke(it)
                    },
                    manual = expanded != null || manual != null,
                    eventExpanded = { events[it.id] == true },
                    onEventChange = { id, open -> events[id] = open },
                    ui = ui, before = false, after = false, standalone = false, running = running,
                )
            }
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

/** The title is measured before Row places its siblings. Keep the existing
 * one-line alignment and use the actual first line when the title wraps. */
private class StepAlignment(private val region: MessageRegion) : Alignment.Vertical {
    fun center(height: Int): Float {
        val text = region.textLayout?.takeIf { it.lineCount > 1 } ?: return height / 2f
        return (height - text.size.height) / 2f + text.getLineBottom(0) / 2f
    }

    override fun align(size: Int, space: Int): Int =
        (center(space) - size / 2f).roundToInt().coerceAtLeast(0)
}

@Composable
internal fun WorkStepContent(
    step: WorkStep, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, manual: Boolean,
    eventExpanded: (ToolEvent) -> Boolean, onEventChange: (String, Boolean) -> Unit,
    ui: ChatUi, before: Boolean, after: Boolean, standalone: Boolean, running: Boolean,
    headingOnly: Boolean = false, firstInHistory: Boolean = false,
) {
    val touch = getPlatform().usesTouchLayout
    val space = Aurora.spacing
    val colors = Aurora.colors
    val stepArea = rememberMessageRegion(MessageTarget(MessagePart.Step, step.id))
    val stepSelection = rememberSelectionState()
    val anchor = rememberDisclosureTarget()
    val canToggle = step.expandable && (step.status != WorkStatus.Running || ui.slots.expandedWork == null)
    val fold = if (expanded && !standalone && canToggle) ChatOption(S.ChatCollapseStep.text, ChatIcons.Minus) {
        anchor.hold()
        onExpandedChange(false)
    } else null
    val hasEvents = step.expandable
    val summary = step.summary?.takeIf { it.isNotBlank() }
    val section = workSection(expanded || standalone, running = step.status == WorkStatus.Running,
        manual = manual, hasResult = summary != null, stage = true)
    observeMotion("work-step") {
        mapOf("reveal" to section.progress)
    }
    // Each keyed arrival captures its initial decision once. Distinguish restored
    // calls from later inserts without rebuilding an ID set on every stream update.
    val history = remember { object { var restored = false } }
    val arrivals = if (headingOnly || !section.present) emptyList() else step.events.map { call ->
        key(call.id) {
            rememberWorkArrival(history.restored && !touch && running && section.open)
        }
    }
    if (!history.restored) SideEffect { history.restored = true }
    val offset = if (touch) 40.dp else 18.dp
    if (before) Spacer(Modifier.height(12.dp).workLine())
    val current = step.status == WorkStatus.Running
    // Keep the outgoing request and its gap together until the only call takes over the rail.
    val header = stageHeader(standalone, current, summary != null, firstInHistory)
    val request = firstInHistory && !touch && (current || standalone && header.present)
    val title = if (request) S.StreamingRequestTitle.text else step.title
    Column(Modifier.fillMaxWidth().messageRegion(stepArea, title, stepSelection, fold,
        format = OutputKind.Text)) {
        WorkDetails(header, fade = standalone, outgoingTitle = standalone) {
            Column {
                val target = when {
                    touch -> 48.dp
                    request -> 20.dp
                    else -> 24.dp
                }
                val alignment = remember(stepArea) { StepAlignment(stepArea) }
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                val focus = rememberFocusVisibility()
                val state = if (expanded) S.Expanded.text else S.Collapsed.text
                val status = step.status.label.text
                val click = if (!canToggle) Modifier else Modifier
                    .selectableDisclosure(Aurora.shapes.small, interaction, stepSelection) {
                        anchor.hold()
                        onExpandedChange(!expanded)
                    }
                Row(anchor.modifier.fillMaxWidth().testTag("step-${step.id}")
                    .workMarker(step.status, if (request) WorkMarker.Request else WorkMarker.Stage,
                        before, after || summary != null || (section.present && hasEvents),
                        next = arrivals.firstOrNull().takeIf { summary == null }, titleCenter = alignment::center)
                    .then(focus.observer).then(click).heightIn(min = target)
                    .semantics { stateDescription = if (canToggle) "$status · $state" else status }
                    .padding(start = offset, end = if (hasEvents) space.medium else 0.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        SelectionContainer(modifier = Modifier.weight(1f, fill = false), state = stepSelection) {
                            BasicText(title, Modifier.onPlaced { stepArea.textCoordinates = it },
                                onTextLayout = { stepArea.textLayout = it },
                                style = (if (request) Aurora.typography.detail else Aurora.typography.titleMedium).copy(
                                    color = if (current && !request) colors.chatInk else colors.chatTool,
                                    fontWeight = FontWeight.Normal, platformStyle = LocalWorkTextStyle.current))
                        }
                        if (request) {
                            val opacity = requestDotOpacity()
                            Canvas(Modifier.align(alignment).padding(start = 2.dp).size(18.dp, 20.dp).testTag("request-dots")) {
                                repeat(3) { index ->
                                    drawCircle(colors.chatQuoteReplyAccent, 1.5.dp.toPx(),
                                        Offset((2.5f + index * 6f).dp.toPx(), 12.5.dp.toPx()), alpha = opacity(index))
                                }
                            }
                        }
                        if (canToggle) {
                            val opacity = stageHoverAlpha(touch || hovered || focus.visible)
                            val angle = workArrow(expanded)
                            Icon(TranscriptIcons.Expand, null,
                                Modifier.align(alignment).padding(start = space.small).size(16.dp)
                                    .offset(y = if (touch) 0.dp else 2.dp)
                                    .graphicsLayer { alpha = opacity.value; rotationZ = angle.value },
                                tint = colors.chatTool)
                        }
                    }
                    if (hasEvents && !request) {
                        val count = countLabel(step.events.size, S.ChatCallOne, S.ChatCallFew, S.ChatCallMany)
                        BasicText(count, Modifier.align(alignment), style = Aurora.typography.caption.copy(color = colors.chatTool, platformStyle = LocalWorkTextStyle.current))
                    }
                }
            }
        }
        // The rail is structural. It follows the measured height, never the
        // alpha or vertical drift of the outgoing commands.
        val connecting = section.completing && (after || summary != null)
        if (!headingOnly) WorkDetails(section, modifier = if (connecting) Modifier.workLine() else Modifier) {
            Column {
                step.events.forEachIndexed { i, event ->
                    key(event.id) {
                        val entrance = arrivals[i]
                        val next = arrivals.getOrNull(i + 1)
                        WorkEventSlot(entrance) {
                            if (i > 0) Spacer(Modifier.height(space.small).workLine(entrance))
                            else WorkDetails(header) {
                                Spacer(Modifier.height(space.small).workLine(entrance))
                            }
                            CompositionLocalProvider(LocalStageHeader provides header) {
                                ToolEventRow(
                                    event, step.id, eventExpanded(event),
                                    { onEventChange(event.id, it) }, ui, before || !standalone || i > 0,
                                    after || i < step.events.lastIndex || summary != null, offset,
                                    entrance, next, standalone,
                                )
                            }
                        }
                    }
                }
            }
        }
        // A stage result remains readable when the event list is folded.
        if (!headingOnly && summary != null) {
            StageResult(if (standalone) header else section, modifier = Modifier.workLine()) {
                BasicText(summary, Modifier.fillMaxWidth().workLine()
                    .padding(start = offset, top = if (hasEvents) space.small else space.extraSmall),
                    style = messageStyle())
            }
        }
    }
}
