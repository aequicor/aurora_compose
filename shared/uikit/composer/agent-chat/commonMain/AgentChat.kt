package ru.aequicor.uikit.chat

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.ChatTailVisibility
import ru.aequicor.uikit.motion.DisclosureViewport
import ru.aequicor.uikit.motion.LocalDisclosureViewport
import ru.aequicor.uikit.motion.rememberChatTailScroll
import ru.aequicor.uikit.motion.replyArrival
import ru.aequicor.uikit.motion.rememberWorkArrival
import ru.aequicor.uikit.primitives.chatBackdrop
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/**
 * Embedded conversation with no connection to an engine. Share [state] between presentations of
 * the same chat, and pass results back to it from [onAction]. Use a bounded height for the feed.
 * By default Classic shows the Aurora wallpaper and Monochrome a plain backdrop. Supply
 * [backdropColor] to use a solid canvas from the embedding screen instead.
 */
@Composable
fun AuroraAgentChat(
    state: AgentChatState,
    onAction: (ChatAction) -> Unit,
    modifier: Modifier = Modifier,
    services: ChatServices = ChatServices(),
    backdropColor: Color = Color.Unspecified,
    header: ChatHeader? = null,
) = AuroraAgentChat(state, onAction, modifier, services, backdropColor, header, ChatSlots())

/** The same chat with host-provided slots and optional controlled interactions. */
@Composable
fun AuroraAgentChat(
    state: AgentChatState,
    onAction: (ChatAction) -> Unit,
    modifier: Modifier = Modifier,
    services: ChatServices = ChatServices(),
    backdropColor: Color = Color.Unspecified,
    header: ChatHeader? = null,
    slots: ChatSlots,
) {
    key(state) {
        val scope = rememberCoroutineScope()
        val actions = rememberUpdatedState(onAction)
        val dependencies = rememberUpdatedState(services)
        val extensions = rememberUpdatedState(slots)
        val ui = remember { ChatUi(state, scope, actions, dependencies, extensions = extensions) }
        val snap = state.snapshot
        SideEffect {
            ui.syncWork(slots.expandedWork)
            ui.toolbarAtEnd = slots.top == null && (header?.contextPercent != null ||
                snap.capabilities.showSubagents && snap.subagents.isNotEmpty())
            ui.applyingMode = header?.mode?.let { it.engineId == snap.settings?.applied?.engine && it.pending != null } == true
        }
        val childId = ui.child
        val child = if (childId != null && snap.capabilities.showSubagents) {
            snap.subagents.find { it.id == childId }
        } else null
        if (childId != null && child == null) SideEffect {
            if (ui.child == childId) ui.child = null
        }
        LaunchedEffect(child?.id) { ui.selection.clear() }
        val drop = services.files?.dropTarget
        val attachmentInput = if (ui.acceptsFiles && !ui.importing && drop != null) {
            drop { files -> ui.importFiles { files } }
        } else Modifier
        val space = Aurora.spacing
        val colors = Aurora.colors
        val wallpaper = rememberPromptWallpaper()
        BoxWithConstraints(
            modifier.fillMaxWidth().clipToBounds().testTag("agent-chat").then(attachmentInput)
                .onGloballyPositioned { ui.visibleBounds = it.boundsInWindow().roundToIntRect() }
                .pointerInput(ui) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press && event.buttons.isPrimaryPressed &&
                                !event.keyboardModifiers.isCtrlPressed && !event.keyboardModifiers.isMetaPressed
                            ) ui.selection.kept.clear()
                        }
                    }
                }.onPreviewKeyEvent { event ->
                    if (event.key == Key.Escape && event.type == KeyEventType.KeyDown && ui.selection.kept.isNotEmpty()) {
                        ui.selection.clear()
                        true
                    } else if (event.key == Key.Escape && event.type == KeyEventType.KeyDown && ui.child != null) {
                        ui.child = null
                        true
                    } else false
                },
        ) {
            Box(Modifier.matchParentSize().then(wallpaper?.source ?: Modifier).chatBackdrop(backdropColor))
            val height = if (constraints.hasBoundedHeight) maxHeight else 540.dp
            val width = maxWidth
            val narrow = width < 380.dp
            val compact = narrow || height < 380.dp
            val inset = if (compact) space.small else space.medium
            val panelWidth = slots.contentWidth?.coerceIn(360.dp, 1_600.dp) ?: 760.dp
            val side = if (getPlatform().usesTouchLayout) space.medium else if (maxWidth >= panelWidth + space.small * 2) 0.dp else space.small
            val request = state.requests.current?.takeIf { child == null || it.request.subagentId == child.id }
            ChatViewport(Modifier.fillMaxWidth().height(height), header = {
                if (child != null) SubagentHeader(child, ui)
                else if (slots.top != null) {
                    Box(Modifier.fillMaxWidth().heightIn(max = height * .4f), contentAlignment = Alignment.TopCenter) {
                        slots.top.invoke()
                    }
                } else AgentBar(ui, header, Modifier.padding(horizontal = space.small, vertical = 0.dp)
                    .widthIn(max = panelWidth).fillMaxWidth().padding(top = space.medium))
                snap.disconnected?.let { reason ->
                    Row(Modifier.widthIn(max = panelWidth).padding(start = space.small, end = space.small, top = space.small)
                        .chatIsland(Aurora.shapes.medium, colors.surface).padding(horizontal = space.small),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(reason.ifBlank { S.ChatDisconnected.text }, Modifier.weight(1f, fill = false),
                            style = Aurora.typography.bodySmall, color = colors.danger)
                        InlineAction(S.ChatReconnect.text) { ui.emit(ChatAction.Reconnect(state.chatId)) }
                    }
                }
            }, footer = {
                if (request != null) {
                    RequestPanel(ui, Modifier.widthIn(max = panelWidth).fillMaxWidth()
                        .padding(horizontal = inset, vertical = space.extraSmall)
                        .heightIn(max = height * if (child == null) .44f else .68f))
                }
                if (child == null && slots.aboveComposer != null) {
                    val limit = if (slots.readOnly) .72f else if (request == null) .42f else .22f
                    Column(
                        Modifier.widthIn(max = panelWidth).fillMaxWidth().heightIn(max = height * limit)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { slots.aboveComposer.invoke() }
                }
                if (child == null && !slots.readOnly) {
                    CompositionLocalProvider(LocalPromptWallpaper provides wallpaper) {
                        Composer(ui, width, height, Modifier.widthIn(max = panelWidth).fillMaxWidth()
                            .padding(start = side, end = side, bottom = inset, top = space.extraSmall)
                            .heightIn(max = height * if (request == null) .72f else .42f), overlay = true)
                    }
                }
            }) { top, bottom, viewport ->
                // Message IDs are local to a history. Keep row menus, selection and
                // in-flight replies from being reused by a different conversation.
                val gutter = (width - minOf(width, panelWidth)) / 2 + side
                CompositionLocalProvider(LocalReadingWidth provides panelWidth) {
                    key(child?.id) { Transcript(ui, child, compact, width, top, bottom, viewport, gutter, inset) }
                }
            }
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

@Composable
internal fun BoxScope.ChatNotice(ui: ChatUi) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    ui.notice?.let { notice ->
        LaunchedEffect(notice) { delay(2800); ui.notice = null }
        Row(Modifier.align(Alignment.TopCenter).padding(space.small)
            .chatIsland(Aurora.shapes.medium, colors.menuSurface)
            .padding(horizontal = space.small).semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically) {
            Text(notice.text, Modifier.weight(1f, fill = false), style = Aurora.typography.bodySmall,
                color = colors.textPrimary)
            ChatIcon(AuroraIcons.Close, S.Close.text, size = 28.dp) { ui.notice = null }
        }
    }
}

@Composable
private fun BoxScope.Transcript(
    ui: ChatUi, child: ChatSubagent?, compact: Boolean, width: Dp, header: Int, footer: Int, viewport: Int,
    composerGutter: Dp, composerInset: Dp,
) {
    val snap = ui.state.snapshot
    val messages = if (child == null) snap.messages else child.history.orEmpty()
    val reading = if (child == null) ui.reading else remember(child.id) { ReadingPosition() }
    val list = reading.list
    val pin = remember(list) { DisclosureViewport(list, ui.scope) }
    DisposableEffect(pin) { onDispose { pin.release() } }
    val density = LocalDensity.current
    val top = with(density) { header.toDp() }
    val bottom = with(density) { footer.toDp() }
    val space = Aurora.spacing
    val colors = Aurora.colors
    val touch = getPlatform().usesTouchLayout
    val holdForActions = touch && width < MessageRail + (MessageTouchTarget + space.extraSmall) * 2
    val newest = messages.lastOrNull()
    val away by remember(list) { derivedStateOf { list.canScrollBackward } }
    // A running reply can append rows without changing its message id. Follow new
    // actions only while already at the tail. Opening an existing log keeps its anchor.
    val newestStep = (newest as? AgentMessage)?.workSteps?.lastOrNull()
    LaunchedEffect(reading, newest?.id, newestStep?.id, newestStep?.events?.lastOrNull()?.id) {
        if (newest != null && reading.following && !pin.holding && ui.navigation.pending == null) {
            pin.release()
            list.scrollToItem(0)
        }
        snapshotFlow { list.canScrollBackward }.collect { reading.following = !it }
    }
    val readingBottom = viewport - footer
    LaunchedEffect(reading, readingBottom) {
        val previous = reading.previousBottom
        reading.previousBottom = readingBottom
        if (previous > 0 && previous != readingBottom && away &&
            !list.isScrollInProgress && ui.navigation.pending == null) {
            list.scrollBy((previous - readingBottom).toFloat())
        }
    }
    if (messages.isEmpty()) {
        Column(Modifier.fillMaxSize().historyEdges(header, footer).padding(top = top, bottom = bottom).padding(space.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.small, Alignment.CenterVertically)) {
            val placeholder = ui.slots.empty
            if (child == null && placeholder != null) placeholder()
            else if (child == null) {
                if (!compact) Icon(AuroraIcons.Sparkles, null, Modifier.size(30.dp), tint = colors.primary)
                Text(S.ChatStart.text, style = Aurora.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            } else when {
                child.error != null -> {
                    Text(child.error, color = colors.danger, style = Aurora.typography.bodySmall)
                    ChatButton(S.ChatRetryLoad.text) { ui.emit(ChatAction.OpenSubagent(ui.state.chatId, child.id)) }
                }
                child.output != null -> ReadDocument(ChatDraft(child.output.sanitizedText()), ui)
                child.history == null -> Text(S.ChatLoading.text, color = colors.textSecondary)
                else -> Text(S.ChatNoHistory.text, color = colors.textSecondary)
            }
        }
        return
    }
    // A hosted prompt can appear before the turn exists. Its reply ID is not
    // authoritative until the first reply arrives, and may still name an older answer.
    var waitingFor by remember(ui) { mutableStateOf<String?>(null) }
    val waiting = child == null && newest is UserMessage && snap.disconnected == null &&
        snap.turn?.stopping != true && snap.requests.pending.isEmpty() &&
        (newest.delivery == Delivery.Sending || newest.delivery == Delivery.Delivered &&
            snap.turn?.userId == newest.id && waitingFor == newest.id)
    val showTools = snap.capabilities.showTools
    // A trailing meter or agents menu can occupy the same corner as the
    // first prompt. A left-only picker needs no empty row above the chat.
    val liftReserve = if (!touch && child == null && ui.toolbarAtEnd && header > 0 && showTools &&
        messages.first() is UserMessage && (messages.size == 1 && (waiting || snap.turn?.userId == messages.first().id) ||
            (messages.getOrNull(1) as? AgentMessage)?.hasWorkHistory == true)
    ) 32.dp else 0.dp
    val live = LocalLiveToolOutput.current
    val rows by remember(messages, ui, child?.id, touch, showTools, live, waiting) {
        derivedStateOf { TranscriptRows(messages, ui, touch, showTools, live, waiting) }
    }
    // Continue the prompt's sweep across acknowledgement and the first real
    // reply, including a reply delivered in one packet. Never replay history.
    val arriving = remember(ui, child?.id, newest?.id, waiting) {
        when {
            waiting -> newest.id
            child != null || newest !is AgentMessage || newest.id in ui.shown -> null
            waitingFor != null && messages.getOrNull(messages.lastIndex - 1)?.id == waitingFor -> waitingFor
            newest.status == ReplyStatus.Running -> newest.id
            else -> null
        }
    }
    if (child == null) SideEffect {
        waitingFor = newest?.id.takeIf { waiting }
        if (newest is AgentMessage) ui.shown.add(newest.id)
    }
    // Clocks belong to the running reply. Recomposition or scrolling a lazy
    // item back into view must not count as the arrival of another call.
    val virtual = rows.newestFirstRow > 0 && (newest as? AgentMessage)?.status == ReplyStatus.Running
    val call = newestStep?.events?.lastOrNull()
    val initialStep = remember(newest?.id) { newestStep?.id }
    val initialCall = remember(newest?.id) { call?.id }
    val stageArrival = key(newest?.id, newestStep?.id) {
        val progress = (newest as? AgentMessage)?.workSteps
        val afterResult = progress != null && !progress.getOrNull(progress.lastIndex - 1)?.summary.isNullOrBlank()
        rememberWorkArrival(virtual && newestStep != null && newestStep.id != initialStep, followsResult = afterResult)
    }
    val callArrival = key(newest?.id, newestStep?.id, call?.id) {
        rememberWorkArrival(virtual && call != null && call.id != initialCall)
    }
    if (child == null) HostedTranscript(ui, rows, messages.first().id)
    SideEffect { ui.navigation.applyHeading(rows, list) }
    ui.navigation.Follow(ui, list, pin, header, footer, viewport, rows)
    CompositionLocalProvider(LocalDisclosureViewport provides pin) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("chat-feed").historyEdges(header, footer)
                .then(ui.navigation.modifier).historyHeadroom(header)
                .replyArrival(arriving, list, rows.newestFirstRow)
                .then(pin.modifier),
            state = list,
            reverseLayout = true,
            verticalArrangement = Arrangement.Top,
            contentPadding = PaddingValues(
                top = top * 2 + space.medium + liftReserve,
                bottom = bottom + if (touch || footer == 0) space.medium else space.large,
            ),
        ) {
            items(rows.size, key = rows::key, contentType = { rows.interval(it).type }) { index ->
                val item = rows.interval(index)
                if (item.type == "pending") {
                    PendingReply(item.message.id, touch)
                    return@items
                }
                val arrival = when {
                    !virtual || index > rows.newestFirstRow || item.step !== newestStep -> null
                    item.type == "stage" || item.type == "step" -> stageArrival
                    item.type == "tool" && item.event === call -> callArrival
                    else -> null
                }
                val footerSlot = ui.slots.messageFooter
                val last = index == 0 || (waiting && index == 1) || rows.interval(index - 1).message.id != item.message.id
                if (child == null && footerSlot != null && last) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val source = item.message
                        val placeholder = source is AgentMessage && source.status == ReplyStatus.Completed &&
                            source.text.isBlank() && source.workSteps.isEmpty() && source.files.isEmpty() &&
                            source.error == null && source.interim.isNullOrBlank()
                        if (!placeholder) rows.RowAt(index, ui, list, holdForActions, arrival)
                        footerSlot(source)
                    }
                } else rows.RowAt(index, ui, list, holdForActions, arrival)
            }
        }
    }
    if (child == null) {
        val overlay = ui.slots.transcriptOverlay
        if (overlay != null) overlay(list, PaddingValues(top = top, bottom = bottom)) {
            ui.navigation.cancel()
            pin.release()
            reading.following = false
        }
    }
    val sideTail = child == null && composerGutter >= space.medium + workingBubbleWidth + space.small
    val placement = if (sideTail) Modifier.align(Alignment.BottomEnd)
        .padding(end = space.medium, bottom = composerInset + space.extraSmall)
    else Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + space.small)
    val scrollToTail = rememberChatTailScroll(list)
    ChatTailVisibility(away, placement) {
        val working = snap.disconnected == null && if (child == null) {
            snap.activity == ChatActivity.Running
        } else {
            child.status == WorkStatus.Running
        }
        AuroraWorkingBubble(
            modifier = Modifier.testTag("chat-tail"),
            showArrow = !working,
            enabled = away,
            onClick = {
                pin.release()
                ui.navigation.cancel()
                // The scroll observer resumes following only when the animation reaches the tail.
                scrollToTail()
            },
        )
    }
}

@Composable
private fun SubagentHeader(child: ChatSubagent, ui: ChatUi) {
    Row(Modifier.widthIn(max = 760.dp).padding(Aurora.spacing.small)
        .chatIsland(Aurora.shapes.large, glass = true).padding(Aurora.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        ChatIcon(AuroraIcons.ChevronLeft, S.ChatReturn.text, Modifier.testTag("subagent-back")) { ui.child = null }
        Column(Modifier.weight(1f, fill = false).padding(end = Aurora.spacing.medium)) {
            Text(child.title, color = Aurora.colors.textPrimary, style = Aurora.typography.label, fontWeight = FontWeight.SemiBold)
            Text("${S.ChatSubagent.text} · ${child.status.label.text}", color = Aurora.colors.textTertiary, style = Aurora.typography.caption)
        }
    }
}
