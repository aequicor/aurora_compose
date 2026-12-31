package ru.aequicor.uikit.chat

import androidx.compose.foundation.gestures.scrollBy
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
import kotlinx.coroutines.launch
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.ChatTailVisibility
import ru.aequicor.uikit.motion.DisclosureViewport
import ru.aequicor.uikit.motion.LocalDisclosureViewport
import ru.aequicor.uikit.primitives.chatBackdrop
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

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
) {
    key(state) {
        val scope = rememberCoroutineScope()
        val actions = rememberUpdatedState(onAction)
        val dependencies = rememberUpdatedState(services)
        val ui = remember { ChatUi(state, scope, actions, dependencies) }
        val snap = state.snapshot
        val childId = ui.child
        val child = if (childId != null && snap.capabilities.showSubagents) {
            snap.subagents.find { it.id == childId }
        } else null
        if (childId != null && child == null) SideEffect {
            if (ui.child == childId) ui.child = null
        }
        LaunchedEffect(child?.id) { ui.selection.clear() }
        val drop = services.files?.dropTarget
        val attachmentInput = if (snap.capabilities.attachments && drop != null && child == null) {
            drop { files -> ui.importFiles { files } }
        } else Modifier
        val space = Aurora.spacing
        val colors = Aurora.colors
        BoxWithConstraints(
            modifier.fillMaxWidth().chatBackdrop(backdropColor).clipToBounds().testTag("agent-chat").then(attachmentInput)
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
            val height = if (constraints.hasBoundedHeight) maxHeight else 540.dp
            val width = maxWidth
            val narrow = width < 380.dp
            val compact = narrow || height < 380.dp
            val inset = if (compact) space.small else space.large
            val side = if (getPlatform().usesTouchLayout) space.medium else if (maxWidth > 760.dp + space.large * 2) 0.dp else space.small
            val request = state.requests.current?.takeIf { child == null || it.request.subagentId == child.id }
            ChatViewport(Modifier.fillMaxWidth().height(height), header = {
                if (child != null) SubagentHeader(child, ui)
                else if (snap.settings != null) AgentBar(ui, narrow, Modifier.widthIn(max = 760.dp).fillMaxWidth()
                    .padding(start = space.small, end = space.small, top = space.medium))
                snap.disconnected?.let { reason ->
                    Row(Modifier.widthIn(max = 760.dp).padding(start = space.small, end = space.small, top = space.small)
                        .chatIsland(Aurora.shapes.medium, colors.surface).padding(horizontal = space.small),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(reason.ifBlank { S.ChatDisconnected.text }, Modifier.weight(1f, fill = false),
                            style = Aurora.typography.bodySmall, color = colors.danger)
                        InlineAction(S.ChatReconnect.text) { ui.emit(ChatAction.Reconnect(state.chatId)) }
                    }
                }
            }, footer = {
                if (request != null) {
                    RequestPanel(ui, Modifier.widthIn(max = 760.dp).fillMaxWidth()
                        .padding(horizontal = inset, vertical = space.extraSmall)
                        .heightIn(max = height * if (child == null) .44f else .68f))
                }
                if (child == null) {
                    Composer(ui, compact, Modifier.widthIn(max = 760.dp).fillMaxWidth()
                        .padding(start = side, end = side, bottom = inset, top = space.extraSmall)
                        .heightIn(max = height * if (request == null) .72f else .42f))
                }
            }) { top, bottom, viewport ->
                // Message IDs are local to a history. Keep row menus, selection and
                // in-flight replies from being reused by a different conversation.
                key(child?.id) { Transcript(ui, child, compact, width, top, bottom, viewport) }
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
    val sideTail = !touch && width >= 760.dp + (32.dp + (space.medium + space.small) * 2) * 2
    val newest = messages.lastOrNull()
    val away by remember(list) { derivedStateOf { list.canScrollBackward } }
    LaunchedEffect(reading, newest?.id) {
        if (newest != null && reading.following && !pin.holding) {
            pin.release()
            list.scrollToItem(0)
        }
        snapshotFlow { list.canScrollBackward }.collect { reading.following = !it }
    }
    val readingBottom = viewport - footer
    LaunchedEffect(reading, readingBottom) {
        val previous = reading.previousBottom
        reading.previousBottom = readingBottom
        if (previous > 0 && previous != readingBottom && away && !list.isScrollInProgress) {
            list.scrollBy((previous - readingBottom).toFloat())
        }
    }
    if (messages.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(top = top, bottom = bottom).padding(space.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.small, Alignment.CenterVertically)) {
            if (child == null) {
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
    if (child == null) ui.navigation.Follow(ui, list, pin, header, footer, viewport)
    val bar = if (child == null && snap.settings != null && snap.disconnected == null) {
        ui.barBounds.takeUnless { it.isEmpty }?.translate(-ui.visibleBounds.left, -ui.visibleBounds.top)
    } else null
    CompositionLocalProvider(LocalDisclosureViewport provides pin) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("chat-feed").historyEdges(header, footer, bar)
                .then(if (child == null) ui.navigation.modifier else Modifier).then(pin.modifier),
            state = list,
            reverseLayout = true,
            verticalArrangement = Arrangement.Top,
            contentPadding = PaddingValues(
                top = top + space.medium,
                bottom = bottom + space.medium,
            ),
        ) {
            items(
                count = messages.size,
                key = { messages[messages.lastIndex - it].id },
                contentType = {
                    when (messages[messages.lastIndex - it]) {
                        is UserMessage -> "user"
                        is AgentMessage -> "agent"
                        is RequestRecord -> "request"
                    }
                },
            ) { i ->
                val index = messages.lastIndex - i
                val message = messages[index]
                val previous = messages.getOrNull(index - 1)
                val gap = when {
                    previous == null -> 0.dp
                    getPlatform().usesTouchLayout -> 14.dp
                    message is AgentMessage && previous is AgentMessage &&
                        (message.promptId ?: message.id) == (previous.promptId ?: previous.id) -> space.small
                    message is UserMessage && previous is UserMessage &&
                        (message.promptId ?: message.id) == (previous.promptId ?: previous.id) -> space.small
                    else -> space.medium
                }
                MessageBubble(message, ui, Modifier.padding(top = gap), holdForActions, previous)
            }
        }
    }
    val placement = if (sideTail) Modifier.align(Alignment.BottomEnd)
        .padding(end = space.medium + space.small, bottom = space.large + space.extraSmall)
    else Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + space.small)
    ChatTailVisibility(away, placement) {
        Box(Modifier.chatIsland(Aurora.shapes.pill)) {
            ChatIcon(AuroraIcons.ChevronDown, S.ChatToTail.text, Modifier.testTag("chat-tail"), enabled = away) {
                pin.release()
                ui.navigation.cancel()
                reading.following = true
                ui.scope.launch { list.scrollToItem(0) }
            }
        }
    }
}

@Composable
private fun SubagentHeader(child: ChatSubagent, ui: ChatUi) {
    Row(Modifier.widthIn(max = 760.dp).padding(Aurora.spacing.small)
        .chatIsland(Aurora.shapes.large).padding(Aurora.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        ChatIcon(AuroraIcons.ChevronLeft, S.ChatReturn.text, Modifier.testTag("subagent-back")) { ui.child = null }
        Column(Modifier.weight(1f, fill = false).padding(end = Aurora.spacing.medium)) {
            Text(child.title, color = Aurora.colors.textPrimary, style = Aurora.typography.label, fontWeight = FontWeight.SemiBold)
            Text("${S.ChatSubagent.text} · ${child.status.label.text}", color = Aurora.colors.textTertiary, style = Aurora.typography.caption)
        }
    }
}
