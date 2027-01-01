package ru.aequicor.uikit.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** On small touch displays the menu target cannot fit next to the bubble. Keep taps and
 * scrolling available to the content, and open on release after a stationary long press. */
internal fun Modifier.messageHold(label: String, open: (Offset?) -> Unit): Modifier =
    semantics { onLongClick(label) { open(null); true } }.pointerInput(Unit) {
        awaitEachGesture {
            val first = awaitPointerEvent(PointerEventPass.Initial).changes
                .firstOrNull { it.changedToDownIgnoreConsumed() } ?: return@awaitEachGesture
            if (first.type == PointerType.Mouse) return@awaitEachGesture
            val timeout = viewConfiguration.longPressTimeoutMillis
            // A clickable header consumes down in Main. A stationary hold is still
            // valid there, so observe Initial and only consume the qualifying up.
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pointer = event.changes.singleOrNull()?.takeIf { it.id == first.id } ?: return@awaitEachGesture
                if ((pointer.position - first.position).getDistance() > viewConfiguration.touchSlop ||
                    pointer.isOutOfBounds(size, extendedTouchPadding)
                ) return@awaitEachGesture
                if (!pointer.pressed) {
                    if (pointer.uptimeMillis - first.uptimeMillis >= timeout) {
                        pointer.consume()
                        open(pointer.position)
                    }
                    break
                }
            }
        }
    }

@Composable
internal fun MessageBubble(
    message: ChatMessage, ui: ChatUi, modifier: Modifier, holdForActions: Boolean, older: ChatMessage?, detached: Boolean = false,
    replySource: ChatMessage? = null,
) {
    val menu = remember { ChatMenuState() }
    val interactions = remember(ui, message.id, menu) { MessageInteraction(ui, menu, message.id) }
    DisposableEffect(interactions) {
        ui.navigation.rows[message.id] = interactions
        onDispose {
            if (ui.navigation.rows[message.id] === interactions) ui.navigation.rows.remove(message.id)
        }
    }
    CompositionLocalProvider(LocalMessageInteraction provides interactions) {
        MessageFrame(message, ui, modifier, holdForActions, interactions, older, detached, replySource)
    }
}

@Composable
private fun MessageFrame(
    message: ChatMessage, ui: ChatUi, modifier: Modifier, holdForActions: Boolean, targets: MessageInteraction,
    older: ChatMessage?, detached: Boolean, replySource: ChatMessage?,
) {
    val touch = getPlatform().usesTouchLayout
    val user = message as? UserMessage
    val agent = message as? AgentMessage
    val textSelection = rememberSelectionState()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val menu = targets.menu
    val pointer = remember(menu) { MessageHoverArea(menu) }
    val accessFocus = rememberFocusVisibility()
    val selecting = textSelection.selectedTexts.isNotEmpty()
    // A stream can continue in the model while a reader is selecting the displayed revision.
    val held = remember(selecting) { message.text.takeIf { selecting } }
    val bodyText = held ?: message.text
    val content = user?.content ?: remember(bodyText) { ChatDraft(bodyText.sanitizedText()) }
    val copy = rememberMessageCopy(ui)
    val author = if (user != null) S.ChatYou.text else S.ChatAgent.text
    val raw = content.markdown.ifBlank { agent?.interim.orEmpty() }
    val source = remember(message.id, raw, author) { MessageReference(message.id, raw, author) }
    SideEffect { targets.source = source }
    LaunchedEffect(menu.open, holdForActions) {
        if (menu.open && holdForActions) targets.regions.forEach { it.selection?.clear() }
    }
    val history = agent?.takeIf { !detached && it.hasWorkHistory && ui.state.snapshot.capabilities.showTools }
    val running = agent?.status == ReplyStatus.Running
    val disclosure = remember(ui, message.id, ui.child) { ui.disclosure(message.id, running) }
    val expanded = history != null && (running || disclosure.open && !disclosure.running)
    val access = history != null && !running
    val headerInteraction = remember { MutableInteractionSource() }
    val headerSelection = rememberSelectionState()
    val overlay = if (access) workAccess(
        hovered, menu.open || (pointer.connected && !pointer.overBubble), touch || expanded || accessFocus.visible,
        selecting || headerSelection.selectedTexts.isNotEmpty() || targets.selecting,
    ) else MessageReveal.Hidden
    val handoff = remember(message.id) { ReplyHandoff() }
    var lastLive by remember(message.id) { mutableStateOf<AgentMessage?>(null) }
    val finishing = !running && !expanded && lastLive != null && ui.state.snapshot.capabilities.showTools &&
        (history != null || agent?.interim.isNullOrBlank())
    // Keep the last visible rows during the automatic fold. Replacing them by
    // their completed versions could collapse each open step a second time.
    val timeline = if (finishing) lastLive else history
    val animation = if (timeline != null) chatDisclosure(expanded, headerInteraction, finishing)
        else ChatDisclosureMotion.Closed
    if (running) SideEffect { lastLive = history }
    else if (lastLive != null) LaunchedEffect(finishing, animation) {
        if (finishing) snapshotFlow { animation.progress }.first { it <= 0f }
        lastLive = null
    }
    // The desktop affordance lives above the answer. In a conversation only
    // expanded work takes up space. The first message has no preceding row to
    // draw into and touch reserves the visible header as a permanent target.
    val inlineHeader = touch || older == null
    val density = LocalDensity.current
    var headerHeight by remember(density) { mutableIntStateOf(with(density) { 32.dp.roundToPx() }) }
    val headerSpace = if (inlineHeader) workHeaderSpace(access) else null
    // A floating heading fits over the unoccupied corner of a right-aligned
    // prompt. Give it its own temporary strip when the time or text would be
    // hidden. Use the closed width so animation never changes its own policy.
    val safety = with(density) { Aurora.spacing.small.roundToPx() }
    val placement = if (inlineHeader || !access) null else targets.headingPlacement(older, safety)
    val separate = placement == MessageInteraction.HeadingPlacement.InFlow
    val room = if (placement == MessageInteraction.HeadingPlacement.LimitedLift) {
        minOf(headerHeight, with(density) { Aurora.spacing.medium.roundToPx() })
    } else headerHeight
    val showSpace = expanded || separate && overlay.interactive
    val clearance = if (placement != null) historyClearance(showSpace, room, animation) else null
    val anchor = rememberDisclosureTarget()
    val toggle = {
        if (access) {
            anchor.hold()
            disclosure.open = !disclosure.open
            ui.disclosureChanged(message.id, disclosure.open)
        }
    }
    val title = history?.historyTitle().orEmpty()
    val requester = remember { FocusRequester() }
    val workAction = if (access) {
        val all = disclosure.fullyExpanded(history.workSteps, touch) &&
            (history.interim.isNullOrBlank() || disclosure.interimOpen == true)
        ChatOption(if (all) S.ChatCollapseAll.text else S.ChatExpandAll.text,
            if (all) ChatIcons.Minus else TranscriptIcons.Expand) {
            anchor.hold()
            disclosure.setAll(history.workSteps, !all)
            val applyAll = ui.slots.onAllWorkExpanded
            if (ui.child == null && applyAll != null) applyAll(message.id, !all)
            else if (ui.slots.onWorkExpanded != null) {
                ui.disclosureChanged(message.id, !all)
                for (step in history.workSteps) {
                    if (step.expandable) ui.disclosureChanged(message.id, !all, step.id)
                    for (call in step.events) {
                        if (call.disclosable) ui.disclosureChanged(message.id, !all, step.id, call.id)
                    }
                }
            }
            if (!history.interim.isNullOrBlank()) disclosure.interimOpen = !all
        }
    } else null
    val collapse = if (access && expanded) ChatOption(S.ChatCollapseWork.text, ChatIcons.Minus) { toggle() } else null
    val actions = messageOptions(message, source, ui, touch, menu.context, workAction, copy)
    val bodyRegion = rememberMessageRegion(MessageTarget())
    val headerRegion = rememberMessageRegion(MessageTarget(MessagePart.History))
    var inside by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        if (!running && disclosure.running && inside && access) requester.requestFocus()
        disclosure.update(running)
    }
    val keyboard = if (!access) Modifier else Modifier
        .focusRequester(requester)
        .then(accessFocus.observer)
        .semantics {
            contentDescription = title
            role = Role.Button
            onClick { toggle(); true }
        }.onKeyEvent {
            if (!accessFocus.focused || it.key != Key.Enter && it.key != Key.Spacebar && it.key != Key.NumPadEnter) false
            else { if (it.type == KeyEventType.KeyUp) toggle(); true }
        }.focusable()

    MessageFrameRow(message, actions, modifier, menu, pointer, touch, holdForActions, overlay) { surface ->
        val colors = Aurora.colors
        val hold = if (!holdForActions || actions.isEmpty()) Modifier else Modifier.messageHold(S.ChatMore.text) { at ->
            val start = targets.origin?.takeIf { it.isAttached }?.positionInWindow()
            targets.openContext(if (at != null && start != null) start + at else null, touch = true)
        }
        val face = surface.then(keyboard).testTag("message-${message.id}")
        val liveWork = running && history != null
        val workWidth = if (liveWork || detached) agentMessageWidth(touch)
            else timeline?.let { preferredWorkWidth(it, title, true) }
        val closedWidth = history?.let { preferredWorkWidth(it, title, false) }
        // Measure the header at full size and animate only its clearance.
        // It shares the disclosure clock with the timeline and the moving timestamp.
        Layout(contents = listOf({
            if (history != null && (access || headerSpace != null)) {
                val area = if (overlay.interactive) Modifier.hoverable(interaction)
                    .then(if (inlineHeader || separate) Modifier else targets.pointerArea(headerRegion))
                    .messageRegion(headerRegion, title, headerSelection, collapse, format = OutputKind.Text) else Modifier
                WorkHeader(history, expanded, title, toggle, headerInteraction, overlay, animation,
                    headerSelection, headerRegion, anchor.modifier.then(area).onSizeChanged { headerHeight = it.height })
            }
        }, {
            SubcomposeLayout(face.then(pointer.body).hoverable(interaction)
                .messageFace(message, if (detached) MessageReveal.Visible else overlay)
                .messageRegion(bodyRegion, raw, textSelection)
                .replyGrowth(liveWork || detached && running)) { constraints ->
                val hasBody = message.text.isNotEmpty() || message.files.isNotEmpty() ||
                    message is RequestRecord || agent?.error != null || !running || history == null
                val minimum = if (liveWork || detached) constraints.maxWidth
                    else (closedWidth?.roundToPx() ?: 0).coerceIn(constraints.minWidth, constraints.maxWidth)
                val answer = if (hasBody) subcompose("answer") {
                    MessageContent(message, content, ui, touch, textSelection, bodyRegion, workWidth, replySource,
                        if (finishing) ChatDisclosureMotion.Closed else animation)
                }.single().measure(constraints.copy(minWidth = minimum)) else null
                val maximum = maxOf(answer?.width ?: minimum, workWidth?.roundToPx() ?: 0)
                    .coerceAtMost(constraints.maxWidth)
                // Only expanding the timeline can change the width. In particular
                // hovering a short answer must never move its own action button.
                val settled = answer?.width ?: maximum
                val progress = animation.progress
                val width = if (finishing) handoff.width(settled, progress)
                    .coerceIn(constraints.minWidth, constraints.maxWidth) else settled
                val fixed = Constraints.fixedWidth(width)
                val work = if (timeline != null && (expanded || progress > 0f)) subcompose("work") {
                    ChatHistoryReveal(animation) {
                        Box(Modifier.onFocusChanged { inside = it.hasFocus }.focusGroup()) {
                            WorkHistory(timeline, ui, disclosure, collapse)
                        }
                    }
                }.single().measure(Constraints.fixedWidth(if (finishing) handoff.timelineWidth
                    .coerceIn(1.coerceAtMost(constraints.maxWidth), constraints.maxWidth) else maximum)) else null
                val divider = if (answer != null && (work != null || access)) subcompose("divider") {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.borderStrong))
                }.single().measure(fixed) else null
                val historyHeight = (work?.height ?: 0) + (divider?.height ?: 0)
                val total = historyHeight + (answer?.height ?: 0)
                if (running) handoff.capture(width, total, maximum, answer != null)
                val height = if (finishing) handoff.height((answer?.height ?: 0) +
                    if (access) (divider?.height ?: 0) else 0, progress) else total
                layout(width, height) {
                    work?.placeRelative(0, 0)
                    divider?.placeRelative(0, work?.height ?: 0)
                    if (finishing) answer?.placeRelativeWithLayer(0, historyHeight) {
                        alpha = handoff.opacity(progress)
                    } else answer?.placeRelative(0, historyHeight)
                }
            }
        }), modifier = targets.modifier().then(hold).messageShortcuts(targets, copy)) { (heading, reply), constraints ->
            val body = reply.single().measure(constraints)
            val header = heading.singleOrNull()?.measure(Constraints.fixedWidth(body.width))
            val above = if (inlineHeader) {
                ((header?.height ?: 0) * (headerSpace?.value ?: 0f)).roundToInt()
            } else clearance?.value ?: 0
            layout(body.width, above + body.height) {
                header?.placeRelative(0, if (separate) 0 else above - header.height)
                body.placeRelative(0, above)
            }
        }
    }
}

@Composable
private fun MessageContent(
    message: ChatMessage, content: ChatDraft, ui: ChatUi, touch: Boolean, textSelection: SelectionState,
    region: MessageRegion, workWidth: Dp?, replySource: ChatMessage?, motion: ChatDisclosureMotion,
) {
    val user = message as? UserMessage
    val agent = message as? AgentMessage
    val colors = Aurora.colors
    val space = Aurora.spacing
    MessageAnswer(message, touch, workWidth, motion) { textLayout ->
        Column(verticalArrangement = Arrangement.spacedBy(if (message.files.isEmpty()) space.extraSmall else 6.dp)) {
            if (message is RequestRecord) RequestRecordSummary(message)
            if (user != null) user.files.forEach { key(it.id) { FileTile(it, ui, draft = false) } }
            user?.content?.replyTo?.let { reference ->
                val userSource = replySource is UserMessage || (replySource == null && reference.author == S.ChatYou.text)
                val image = if (reference.target.part == MessagePart.Body) {
                    replySource?.files?.firstOrNull { it.image && (it.preview != null || it.bytes != null) }
                } else null
                AuroraMessageReply(reference, fromUser = userSource, thumbnail = image, onFollow = ui::jump)
            }
            val running = agent?.status == ReplyStatus.Running
            val showInterim = agent != null && (!agent.hasWorkHistory || !ui.state.snapshot.capabilities.showTools)
            if (showInterim && (!agent.interim.isNullOrBlank() || running && content.text.isBlank())) {
                ActivityStream(agent, ui)
            }
            val embed = agent != null && ui.services.htmlPreview != null && content.text.isNotEmpty() &&
                agent.files.any { it.html && it.displayInline && !it.htmlSourceUri.isNullOrBlank() }
            if (content.text.isNotEmpty()) {
                val layout: (TextLayoutResult) -> Unit = {
                    region.textLayout = it
                    textLayout(it)
                }
                val text = Modifier.testTag("message-text-${message.id}")
                    .onGloballyPositioned { region.textCoordinates = it }
                if (agent == null) ReadDocument(content, ui, text, layout, textSelection)
                else CompositionLocalProvider(LocalResponseWordLayout provides running) {
                    AuroraStreamingText(
                        text = content.text, streaming = running, presentation = StreamingTextPresentation.Response,
                    ) { displayed ->
                        val visible = if (displayed == content.text) content else remember(displayed) { ChatDraft(displayed) }
                        if (embed) {
                            val items = remember(visible.text, agent.files) {
                                parseDocument(visible.text).withInlineResults(agent.files)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReadDocument(visible, ui, text, layout, textSelection, results = items)
                                ResultFiles(items.trailing, ui)
                            }
                        } else ReadDocument(visible, ui, text, layout, textSelection)
                    }
                }
            }
            if (agent != null && !embed) ResultFiles(agent.files, ui)
            (user?.error ?: agent?.error)?.let {
                Text(it, color = colors.danger, style = Aurora.typography.bodySmall)
            }
            if (ui.state.snapshot.idle && ui.child == null) {
                if (user?.retryAllowed == true && user.delivery == Delivery.Failed) {
                    InlineAction(S.ChatRetry.text, Modifier.testTag("retry-${message.id}")) { ui.emit(ui.state.retryMessage(user.id)) }
                }
                if (agent?.canContinue == true) InlineAction(S.ChatContinue.text) { ui.emit(ui.state.resume(agent.id)) }
                if (agent?.retryAllowed == true) InlineAction(S.ChatRetry.text) { ui.emit(ui.state.resume(agent.id, true)) }
            }
        }
    }
}
