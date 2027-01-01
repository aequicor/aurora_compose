package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** The chat editor without a transcript. Keep one [state] per conversation and
 * acknowledge sends and stops via that state from [onAction]. */
@Composable
fun AuroraPromptComposer(
    state: AgentChatState,
    onAction: (ChatAction) -> Unit,
    modifier: Modifier = Modifier,
    services: ChatServices = ChatServices(),
) {
    key(state) {
        val ui = rememberStandaloneChatUi(state, onAction, services)
        val drop = services.files?.dropTarget
        val input = if (state.snapshot.capabilities.attachments && drop != null) {
            drop { files -> ui.importFiles { files } }
        } else Modifier
        BoxWithConstraints(modifier.fillMaxWidth().then(input)) {
            // A stand-alone editor may live in a vertically scrolling layout.
            val viewport = if (constraints.hasBoundedHeight) Modifier else Modifier.heightIn(max = 360.dp)
            Composer(ui, maxWidth, maxHeight, viewport.fillMaxWidth())
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

@Composable
internal fun Composer(ui: ChatUi, width: Dp, height: Dp, modifier: Modifier, overlay: Boolean = false) {
    val state = ui.state
    val snapshot = state.snapshot
    val draft = state.draft
    val colors = Aurora.colors
    val space = Aurora.spacing
    val touch = getPlatform().usesTouchLayout
    val compact = width < 380.dp || height < 380.dp
    val editingId = draft.editingId
    val original = editingId?.let { id -> snapshot.messages.firstOrNull { it.id == id } as? UserMessage }
    val unavailable = S.ChatUnavailable.text
    val editSource = remember(editingId, original, unavailable) {
        editingId?.let { id ->
            val text = original?.content?.markdown.orEmpty().ifBlank {
                original?.files?.firstOrNull()?.name ?: unavailable
            }
            MessageReference(id, text)
        }
    }
    val pinned = draft.replyTo ?: editSource
    val revision = editSource?.takeIf { draft.replyTo != null }
    val size = if (touch) 48.dp else 32.dp
    val gap = if (compact) space.extraSmall else space.small
    val inset = if (touch) space.extraSmall else space.small + 1.dp
    val textLimit = if (height.value.isFinite()) height / 2 + 50.dp else 310.dp
    val busy = snapshot.turn != null
    val enabled = if (busy) snapshot.canStop else snapshot.canSend && !ui.applyingMode && !ui.importing && ui.review.isEmpty()
    val reveal = remember { BringIntoViewRequester() }
    val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(keyboardHeight, editing) {
        if (editing && keyboardHeight > 0) {
            withFrameNanos { }
            reveal.bringIntoView()
        }
    }
    val activity = when (snapshot.activity) {
        ChatActivity.Sending -> S.ChatSending.text
        ChatActivity.Stopping -> S.ChatStopping.text
        ChatActivity.Waiting -> S.ChatWait.text
        ChatActivity.Running -> S.ChatWorking.text
        ChatActivity.Idle -> null
    }
    val caption = if (ui.importing) S.ChatLoading.text else snapshot.stopError
    val files = draft.files.takeIf { snapshot.capabilities.attachments }.orEmpty()
    val canAttach = snapshot.capabilities.attachments &&
        (ui.services.files?.pick != null || ui.services.files?.paste != null)
    val bodyScroll = rememberScrollState()
    LaunchedEffect(pinned != null, bodyScroll.maxValue) {
        if (pinned != null && bodyScroll.maxValue in 1 until Int.MAX_VALUE) {
            bodyScroll.scrollTo(bodyScroll.maxValue)
        }
    }
    val textStart = if (!touch && !compact && width > 480.dp && !snapshot.capabilities.attachments)
        space.medium else inset
    val pinnedDesktop = pinned != null && !touch
    val replyInset = if (touch) 6.dp else (space.medium + 3.dp - textStart).coerceAtLeast(0.dp)
    Column(
        modifier.bringIntoViewRequester(reveal).testTag("chat-composer")
            .promptGlass(overlay, pinned != null).promptResize()
            .padding(start = textStart, end = inset, top = if (pinned == null) inset else 5.dp,
                bottom = if (pinnedDesktop) space.extraSmall else inset),
    ) {
        if (pinned != null) {
            AuroraChatReply(
                reference = pinned,
                modifier = Modifier.padding(start = replyInset, bottom = if (pinnedDesktop) inset else space.extraSmall)
                    .preserveDraftSelection(ui),
                editing = draft.replyTo == null,
                onFollow = ui::jump,
                onRemove = ui::dismissDraftContext,
            )
        }
        // On a phone the IME leaves room for one action line. Give it both
        // button columns and keep it above the scrolling draft.
        if (touch && revision != null) EditSourceActions(ui, revision)
        Row(Modifier.fillMaxWidth().verticalScroll(bodyScroll),
            verticalAlignment = Alignment.Bottom) {
            if (canAttach) {
                AttachmentControl(ui, Modifier.testTag("chat-attach"))
                Spacer(Modifier.width(gap))
            }
            // The desktop scroll track doubles as the gap before Send. Never
            // add/remove it as the document crosses the overflow threshold.
            Column(Modifier.weight(1f).testTag("prompt-field").heightIn(min = size),
                verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                if (!touch && revision != null) EditSourceActions(ui, revision, Modifier.padding(end = gap))
                // Keep the file targets and the editor anchored to the lower edge during import.
                if (caption != null) {
                    Text(caption, Modifier.padding(horizontal = space.small).semantics { liveRegion = LiveRegionMode.Polite },
                        style = Aurora.typography.caption, color = if (snapshot.stopError != null) colors.danger else colors.textTertiary)
                }
                if (files.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(end = if (touch) 0.dp else gap).heightIn(max = 126.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                        for (file in files) key(file.id) { FileTile(file, ui, draft = true) }
                    }
                }
                ChatEditor(ui, Modifier.fillMaxWidth().onFocusChanged { editing = it.hasFocus }
                    .heightIn(min = size)
                    .padding(vertical = if (touch) space.medium else 5.dp), textLimit, if (touch) space.small else gap)
            }
            if (touch) Spacer(Modifier.width(gap))
            ChatIcon(if (busy) ChatIcons.Stop else TranscriptIcons.Send, if (busy) S.ChatStop.text else S.ChatSend.text,
                Modifier.testTag(if (busy) "chat-stop" else "chat-send")
                    .semantics {
                        activity?.let { stateDescription = it }
                        liveRegion = LiveRegionMode.Polite
                    }, enabled = enabled, primary = true, iconSize = 16.dp, size = size, sendFace = true) {
                if (busy) ui.emit(state.stop()) else ui.send()
            }
        }
    }
}

/** The sent version and the message it answered have independent destinations. */
@Composable
private fun EditSourceActions(ui: ChatUi, source: MessageReference, modifier: Modifier = Modifier) {
    val cancel = S.ChatReplyCancelEdit.text
    Row(modifier.fillMaxWidth().preserveDraftSelection(ui).testTag("chat-edit-source"),
        verticalAlignment = Alignment.CenterVertically) {
        InlineAction(S.ChatBasedOn.text, Modifier.weight(1f)) { ui.jump(source) }
        InlineAction(S.ChatCancel.text,
            Modifier.testTag("chat-cancel-edit").semantics { contentDescription = cancel }) {
            ui.state.editDraft(ui.state.draft.copy(editingId = null))
            ui.focusInput()
        }
    }
}

@AuroraInternalApi
class PromptWallpaper(val source: Modifier, val blurred: Modifier)
@AuroraInternalApi
val LocalPromptWallpaper = staticCompositionLocalOf<PromptWallpaper?> { null }
@Composable
@AuroraInternalApi
expect fun rememberPromptWallpaper(): PromptWallpaper?
internal expect fun Modifier.promptBackdropBlur(): Modifier

@Composable
private fun Modifier.promptGlass(overlay: Boolean, pinned: Boolean): Modifier {
    val shape = if (pinned) Aurora.shapes.fieldPanel else Aurora.shapes.large
    val tint = Aurora.colors.chatComposer
    val solid = pinned || Aurora.palette == AuroraPalette.Monochrome
    val blur = when {
        solid -> Modifier
        overlay -> Modifier.promptBackdropBlur()
        else -> LocalPromptWallpaper.current?.blurred ?: Modifier.promptBackdropBlur()
    }
    return dropShadow(shape, Shadow(16.dp, Color.Black.copy(alpha = .07f), (-3).dp, DpOffset(0.dp, 5.dp)))
        .clip(shape).then(blur).background(if (solid) tint else tint.copy(alpha = .72f))
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
}
