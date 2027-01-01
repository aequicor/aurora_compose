package ru.aequicor.uikit.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.WorkStepContent
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

// A few short labels can share the original message's lazy slot and Motion clock.
// Cap both item count and source size. Never measure large bodies to make this choice.
private fun List<WorkStep>.isCompactSummary(linesPerBlock: Int = 24): Boolean {
    var remaining = 8
    var budget = 2048
    if (size > remaining) return false
    for (step in this) {
        remaining -= step.events.size
        if (remaining < 0) return false
        budget -= step.summary?.length ?: 0
        for (event in step.events) {
            if (event.content.size > 2) return false
            for (block in event.content) {
                if (block is ToolContent.Image || block is ToolContent.File) return false
                budget -= block.source.length
                if (budget < 0 || block.source.count { it == '\n' } >= linesPerBlock) return false
            }
        }
    }
    return budget >= 0
}

/** One interval per block. Neither the list keys nor the strings for offscreen slices
 * are built when a user expands a long result. Positions are stored in reading order. */
internal class TranscriptRows(
    messages: List<ChatMessage>, ui: ChatUi, touch: Boolean, showTools: Boolean, val live: Boolean,
    waiting: Boolean = false,
) {
    internal class Interval(
        val start: Int, val message: ChatMessage, val older: ChatMessage?, val type: String,
        val step: WorkStep? = null, val event: ToolEvent? = null, val blockIndex: Int = 0,
        val block: ToolContent? = null, val before: Boolean = false, val after: Boolean = false,
    ) {
        val prefix = buildString {
            fun segment(id: String) { append(id.length).append(':').append(id) }
            segment(message.id)
            step?.let { segment(it.id) }
            event?.let { segment(it.id) }
            append(':').append(type).append(':').append(blockIndex)
        }
        fun key(row: Int): String = if (type == "bubble") message.id else "work:$prefix:$row"
    }

    private val spans = ArrayList<Interval>(messages.size)
    private val first = mutableMapOf<String, Int>()
    var size = 0
        private set
    val newestFirstRow: Int

    init {
        messages.forEachIndexed { index, message ->
            val older = messages.getOrNull(index - 1)
            first[message.id] = spans.size
            fun add(
                type: String, step: WorkStep? = null, event: ToolEvent? = null, blockIndex: Int = 0,
                block: ToolContent? = null, before: Boolean = false, after: Boolean = false,
            ) {
                spans.add(Interval(size, message, older, type, step, event, blockIndex, block, before, after))
                size += if (block == null) 1 else block.slices.size - if (blockIndex == 0) 1 else 0
            }
            val agent = message as? AgentMessage
            val running = agent?.status == ReplyStatus.Running
            val work = if (showTools && agent != null && agent.hasWorkHistory)
                ui.disclosure(agent.id, running) else null
            fun visible(step: WorkStep) = step.standalone(touch) ||
                (work?.steps?.get(step.id) ?: (step.status == WorkStatus.Running))
            // Keep a single animated surface for a bounded summary. The choice is
            // independent of disclosure, so opening a step never replaces its anchor.
            if (work == null || agent == null || !(running || work.open && !work.running) ||
                (agent.workSteps.size <= 8 && agent.workSteps.none { it.expandable && visible(it) }) ||
                // A controlled, growing transcript can cross the summary budget while the
                // pointer is pressing an older call. Give those steps stable lazy keys from
                // the first live frame instead of replacing the entire bubble mid-gesture.
                (agent.workSteps.isCompactSummary() && !(running && (work.controlled || ui.slots.liveWorkActions)))) {
                add("bubble")
                return@forEachIndexed
            }
            // A live history has no separate header. Keep its padding on the first
            // real row so the rounded corner can be taller than the padding.
            if (!running) add("history")
            if (!agent.interim.isNullOrBlank()) add("interim")
            agent.workSteps.forEachIndexed stage@{ i, step ->
                val standalone = step.standalone(touch)
                val following = i < agent.workSteps.lastIndex
                // An isolated stage can keep two short slices together under
                // the same 2 KiB budget. Its calls then fold as the summary grows.
                if (listOf(step).isCompactSummary(linesPerBlock = 48)) {
                    add("stage", step, before = i > 0, after = following)
                    return@stage
                }
                if (!standalone) add("step", step, before = i > 0, after = following)
                if (visible(step)) step.events.forEachIndexed { j, event ->
                    val opened = work.expanded(step.id, event, live) && event.disclosable
                    add("tool", step, event, before = i > 0 || !standalone || j > 0,
                        after = following || j < step.events.lastIndex || !step.summary.isNullOrBlank())
                    if (opened) {
                        event.outputBlocks.forEachIndexed { k, block ->
                            if (k > 0 || block.slices.size > 1) add("output-" + block.typeKey, step, event, k, block)
                        }
                    }
                }
                if (!step.summary.isNullOrBlank()) add("summary", step)
            }
            if (!running || agent.text.isNotEmpty() || agent.files.isNotEmpty() || agent.error != null) {
                add("divider")
                add("answer")
            }
        }
        newestFirstRow = messages.lastOrNull()?.let { size - 1 - spans[first.getValue(it.id)].start } ?: 0
        // The transient row anchors to the real prompt for scroll persistence.
        // Keep it outside the message index and reveal only this row.
        if (waiting) spans.add(Interval(size++, messages.last(), null, "pending"))
    }

    fun interval(index: Int): Interval {
        val position = size - 1 - index
        val hit = spans.binarySearchBy(position) { it.start }
        return spans[if (hit >= 0) hit else -hit - 2]
    }

    fun key(index: Int): String {
        val span = interval(index)
        return span.key(size - 1 - index - span.start)
    }

    fun message(id: String?): ChatMessage? = first[id]?.let { spans[it].message }

    fun position(id: String, target: MessageTarget): Int? {
        val begin = first[id] ?: return null
        val fallback = size - 1 - spans[begin].start
        for (i in begin until spans.size) {
            val span = spans[i]
            if (span.message.id != id) break
            if (span.type == "bubble") return fallback
            if (target.stepId != null && target.stepId != span.step?.id) continue
            if (span.type == "stage" && target.stepId != null) return size - 1 - span.start
            if (target.eventId != null && target.eventId != span.event?.id) continue
            val block = if (span.event?.readCaption != null && target.blockIndex == 1) 0 else target.blockIndex
            val matches = when (target.part) {
                MessagePart.History -> i == begin
                MessagePart.Step -> span.type == "step"
                MessagePart.Interim -> span.type == "interim"
                MessagePart.Tool -> span.type == "tool"
                MessagePart.Body -> span.type == "answer"
                else -> if (target.eventId == null) span.type == "answer"
                    else if (block == 0 && target.offset == 0) span.type == "tool"
                    else span.block != null && block == span.blockIndex
            }
            if (matches) {
                val skip = if (span.block != null && span.blockIndex == 0) 1 else 0
                return size - 1 - span.start - ((span.block?.slices?.indexAt(target.offset) ?: 0) - skip).coerceAtLeast(0)
            }
        }
        return fallback
    }
}

@Composable
internal fun PendingReply(promptId: String, touch: Boolean) {
    val pending = remember(promptId) { AgentMessage("pending:$promptId", status = ReplyStatus.Running) }
    AuroraChatMessage(
        message = pending,
        modifier = Modifier.padding(top = if (touch) 14.dp else Aurora.spacing.medium).testTag("chat-pending-reply"),
        content = { AuroraStreamingText(text = "", streaming = true) },
    )
}

@Composable
internal fun TranscriptRows.RowAt(
    index: Int, ui: ChatUi, list: LazyListState, holdForActions: Boolean,
    arrival: WorkArrival?,
) {
    val span = interval(index)
    val message = span.message
    val previous = span.older
    val touch = getPlatform().usesTouchLayout
    val space = Aurora.spacing
    val first = index == size - 1 || interval(index + 1).message.id != message.id
    val last = index == 0 || interval(index - 1).message.id != message.id
    val gap = when {
        previous == null || !first -> 0.dp
        touch -> 14.dp
        message is AgentMessage && previous is AgentMessage &&
            (message.promptId ?: message.id) == (previous.promptId ?: previous.id) -> space.small
        message is UserMessage && previous is UserMessage &&
            (message.promptId ?: message.id) == (previous.promptId ?: previous.id) -> space.small
        else -> space.medium
    }
    if (span.type == "bubble" || span.type == "answer") {
        MessageBubble(message, ui, Modifier.padding(top = gap), holdForActions, previous,
            detached = span.type == "answer",
            replySource = (message as? UserMessage)?.content?.replyTo?.let { message(it.sourceId) })
        return
    }
    val agent = message as AgentMessage
    val running = agent.status == ReplyStatus.Running
    val work = ui.disclosure(agent.id, running)
    val step = span.step
    val event = span.event
    val slice = size - 1 - index - span.start
    val rowKey = span.key(slice)
    WorkRowFrame(agent, ui, rowKey, gap, touch, span.type, arrival, first, last) {
        if (first && running) {
            val tag = if (agent.text.isEmpty()) Modifier.testTag("message-${agent.id}") else Modifier
            Column(Modifier.testTag("work-${agent.id}")) { Spacer(tag.height(space.small)) }
        }
        when (span.type) {
            "history" -> {
                val region = rememberMessageRegion(MessageTarget(MessagePart.History))
                val title = workTitle(agent.workSteps.size)
                val anchor = rememberDisclosureTarget()
                val toggle = {
                    anchor.hold()
                    work.open = false
                    ui.disclosureChanged(agent.id, false)
                }
                val interaction = remember { MutableInteractionSource() }
                Column(Modifier.testTag("work-${agent.id}")) {
                    WorkHeader(agent, true, title, toggle, interaction, MessageReveal.Visible,
                        chatDisclosure(true, interaction), region,
                        anchor.modifier.messageRegion(region, title, format = OutputKind.Text))
                    Spacer(Modifier.height(space.small))
                }
            }
            "divider" -> {
                Spacer(Modifier.height(space.small))
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(Aurora.colors.borderStrong))
            }
            "interim" -> ActivityStream(agent, ui, Modifier.padding(bottom = space.small))
            "stage", "step" -> {
                requireNotNull(step)
                val choice = work.steps[step.id]
                WorkStepContent(step, choice ?: (step.status == WorkStatus.Running),
                    { expanded ->
                        work.steps[step.id] = expanded
                        ui.disclosureChanged(agent.id, expanded, step.id)
                    }, choice != null,
                    { work.expanded(step.id, it, live) },
                    { id, open ->
                        work.events[step.id to id] = open
                        ui.disclosureChanged(agent.id, open, step.id, id)
                    },
                    ui, span.before, span.after, step.standalone(touch), running,
                    headingOnly = span.type == "step", firstInHistory = !span.before, messageId = agent.id)
            }
            "summary" -> WorkMarkdown(requireNotNull(step?.summary), ui,
                Modifier.fillMaxWidth().workLine().padding(start = if (touch) 40.dp else 18.dp, top = space.small))
            else -> {
                requireNotNull(event)
                requireNotNull(step)
                val id = step.id to event.id
                val target = MessageTarget(MessagePart.Tool, step.id, event.id)
                val change: (Boolean) -> Unit = { open ->
                    val heading = position(agent.id, target)
                    val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == heading }
                    ui.navigation.holdHeading(agent.id, target, item?.let { it.offset + it.size })
                    work.events[id] = open
                    ui.disclosureChanged(agent.id, open, step.id, event.id)
                }
                when (span.type) {
                    "tool" -> {
                        if (span.before) Spacer(Modifier.height(space.small).workLine())
                        // The first slice is bounded. Keeping it with the tool
                        // prevents a zero-height panel from owning the last corner.
                        val open = work.expanded(step.id, event, live)
                        ToolHeader(event, step.id, open, change, ui = ui, before = span.before, after = span.after,
                            standalone = step.standalone(touch))
                        if (event.disclosable) ToolPanel(event, step.id, open, change, ui)
                    }
                    else -> OutputSlice(event, step.id, requireNotNull(span.block), span.blockIndex,
                        if (span.blockIndex == 0) slice + 1 else slice, ui) {
                        change(false)
                    }
                }
            }
        }
        if (last) Spacer(Modifier.height(space.small))
    }
}

@Composable
private fun WorkRowFrame(
    message: AgentMessage, ui: ChatUi, rowKey: String, gap: Dp, touch: Boolean, type: String, arrival: WorkArrival?,
    first: Boolean, last: Boolean, body: @Composable ColumnScope.() -> Unit,
) {
    val owner = remember(ui, rowKey) { MessageInteraction(ui, ChatMenuState(), message.id) }
    val source = remember(message.id, message.text) { MessageReference(message.id, message.text) }
    SideEffect { owner.source = source }
    DisposableEffect(owner) {
        ui.navigation.fragments.add(owner)
        onDispose { ui.navigation.fragments.remove(owner) }
    }
    val copy = rememberMessageCopy(ui)
    val menu = owner.menu
    val space = Aurora.spacing
    val live = !touch && ui.slots.liveWorkActions && message.status == ReplyStatus.Running
    val disclosure = if (live) ui.disclosure(message.id, true) else null
    val pointer = if (first && live) remember(menu) { MessageHoverArea(menu) } else null
    val hover = if (disclosure == null) Modifier else Modifier.hoverable(disclosure.liveHover)
    val hold = if (touch) Modifier.messageHold(S.ChatMore.text) { at ->
        val origin = owner.origin?.takeIf { it.isAttached }?.positionInWindow()
        owner.openContext(if (origin != null && at != null) origin + at else null, touch = true)
    } else Modifier
    CompositionLocalProvider(LocalMessageInteraction provides owner) {
        MessageRow(false, touch, Modifier.padding(top = gap).then(pointer?.observer ?: Modifier), body = {
            Column(Modifier.widthIn(max = agentMessageWidth(touch)).fillMaxWidth()
                .then(hover).then(pointer?.body ?: Modifier)
                .messageSurface(Aurora.shapes.large, Aurora.colors.surfaceContainer, Aurora.colors.border,
                    if (first) MessageReveal.Hidden else MessageReveal.Visible, joinBottom = !last)
                .then(owner.modifier()).then(hold).messageShortcuts(owner, copy)
                // A stage owns the paired output/result clock. A second spring would
                // reserve stale height below the shrinking panel and break its rail.
                .replyGrowth(message.status == ReplyStatus.Running &&
                    type != "history" && type != "tool" && type != "stage")
                .workArrivalHeight(arrival)
                .padding(horizontal = space.medium), content = body)
        }, badge = {
            if (pointer != null && disclosure != null) {
                val hovered by disclosure.liveHover.collectIsHoveredAsState()
                val focus = rememberFocusVisibility()
                val badge = messageBadge(pointer.connected || hovered, pointer.overBubble || hovered,
                    focus.visible, menu.open, true)
                val work = liveDetailsAction(message, disclosure, ui)
                val actions = messageOptions(message, source, ui, false, menu.context, work, copy)
                SideEffect { pointer.interactive = actions.isNotEmpty() && badge.interactive }
                ChatMenu(TranscriptIcons.Expand, S.ChatMore.text, actions,
                    Modifier.testTag("message-menu-${message.id}").then(focus.observer).then(pointer.trigger),
                    badge = badge, controller = menu, message = true, canHover = badge.interactive)
            } else if (menu.context != null) {
                val actions = messageOptions(message, source, ui, touch, menu.context, null, copy)
                ChatMenu(ChatIcons.More, S.ChatMore.text, actions, controller = menu,
                    message = true, badge = MessageReveal.Hidden)
            }
        }, badgeAtTop = pointer != null)
    }
}

@Composable
private fun liveDetailsAction(message: AgentMessage, work: WorkDisclosure, ui: ChatUi): ChatOption? {
    val steps = message.workSteps
    if (steps.none { step -> step.events.any { it.disclosable } }) return null
    val all = work.fullyExpanded(steps, false)
    return ChatOption(if (all) S.ChatCollapseAll.text else S.ChatExpandAll.text,
        if (all) ChatIcons.Minus else TranscriptIcons.Expand) {
        for (step in steps) {
            if (step.expandable && step.status != WorkStatus.Running) {
                work.steps[step.id] = !all
                ui.disclosureChanged(message.id, !all, step.id)
            }
            for (event in step.events) if (event.disclosable) {
                work.events[step.id to event.id] = !all
                ui.disclosureChanged(message.id, !all, step.id, event.id)
            }
        }
    }
}
