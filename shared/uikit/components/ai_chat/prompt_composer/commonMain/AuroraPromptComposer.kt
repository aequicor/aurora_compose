package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.Image
import ru.aequicor.uikit.effects.hoverAction
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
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
import ru.aequicor.uikit.icons.AuroraIcons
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
    Column(
        modifier.bringIntoViewRequester(reveal).testTag("chat-composer")
            .promptGlass(overlay).promptResize()
            .padding(start = textStart, end = inset, top = if (pinned == null) inset else 5.dp, bottom = inset),
    ) {
        if (pinned != null) {
            AuroraChatReply(
                reference = pinned,
                modifier = Modifier.padding(start = 6.dp, bottom = space.extraSmall)
                    .preserveDraftSelection(ui),
                editing = draft.replyTo == null,
                onFollow = ui::jump,
                onRemove = ui::dismissDraftContext,
            )
        }
        Row(Modifier.fillMaxWidth().verticalScroll(bodyScroll),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(gap)) {
            if (canAttach) AttachmentControl(ui, Modifier.testTag("chat-attach"))
            Column(Modifier.weight(1f).testTag("prompt-field").heightIn(min = size),
                verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                if (editSource != null && draft.replyTo != null) {
                    // A reply being edited has two independent destinations.
                    val cancel = S.ChatReplyCancelEdit.text
                    Row(Modifier.fillMaxWidth().preserveDraftSelection(ui).testTag("chat-edit-source"),
                        verticalAlignment = Alignment.CenterVertically) {
                        InlineAction(S.ChatBasedOn.text, Modifier.weight(1f)) { ui.jump(editSource) }
                        InlineAction(S.ChatCancel.text,
                            Modifier.testTag("chat-cancel-edit").semantics { contentDescription = cancel }) {
                            state.editDraft(state.draft.copy(editingId = null))
                            ui.focusInput()
                        }
                    }
                }
                if (files.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 126.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                        for (file in files) key(file.id) { DraftFile(file, ui) }
                    }
                }
                if (caption != null) {
                    Text(caption, Modifier.padding(horizontal = space.small).semantics { liveRegion = LiveRegionMode.Polite },
                        style = Aurora.typography.caption, color = if (snapshot.stopError != null) colors.danger else colors.textTertiary)
                }
                ChatEditor(ui, Modifier.fillMaxWidth().onFocusChanged { editing = it.hasFocus }
                    .heightIn(min = size)
                    .padding(vertical = if (touch) space.medium else 5.dp), textLimit)
            }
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

@AuroraInternalApi
class PromptWallpaper(val source: Modifier, val blurred: Modifier)
@AuroraInternalApi
val LocalPromptWallpaper = staticCompositionLocalOf<PromptWallpaper?> { null }
@Composable
@AuroraInternalApi
expect fun rememberPromptWallpaper(): PromptWallpaper?
internal expect fun Modifier.promptBackdropBlur(): Modifier

@Composable
private fun Modifier.promptGlass(overlay: Boolean): Modifier {
    val shape = Aurora.shapes.large
    val colors = Aurora.colors
    val tint = colors.chatComposer
    val sheen = Brush.horizontalGradient(
        0f to colors.surfaceContainer.copy(alpha = .18f),
        .38f to Color.Transparent,
        1f to colors.primaryContainer.copy(alpha = .26f),
    )
    val blur = if (overlay) Modifier.promptBackdropBlur()
        else LocalPromptWallpaper.current?.blurred ?: Modifier.promptBackdropBlur()
    return dropShadow(shape, Shadow(16.dp, Color.Black.copy(alpha = .07f), (-3).dp, DpOffset(0.dp, 5.dp)))
        .clip(shape).then(blur).background(tint.copy(alpha = .72f)).background(sheen)
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
}

@Composable
private fun DraftFile(file: ChatFile, ui: ChatUi) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    val shape = Aurora.shapes.small
    val image = rememberImage(file)
    val issue = file.issue(ui.state.snapshot.capabilities)?.label?.text
    val problem = file.error?.ifBlank { S.ChatFileError.text } ?: issue
    val info = when {
        problem != null -> problem
        file.progress != null && file.progress in 0f..1f -> "${(file.progress * 100).toInt()} %"
        file.progress != null -> S.ChatLoading.text
        file.deferred -> S.ChatDeferred.text
        else -> file.effectiveSize?.let(::fileSize) ?: S.ChatUnknownSize.text
    }
    Row(Modifier.fillMaxWidth().clip(shape).background(colors.navigationSelected),
        verticalAlignment = Alignment.CenterVertically) {
        val area = Modifier.weight(1f).testTag("draft-file-${file.id}")
        val action = if (ui.canEditFiles && file.canEdit) area.hoverAction(shape, colors.navigationSelected,
            colors.navigationSelectedHover) { ui.editFile = file } else area.semantics { disabled() }
        Row(action.padding(space.small), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space.small)) {
            if (image != null) Image(image, null, Modifier.size(32.dp).clip(shape))
            else Icon(ChatIcons.File, null, Modifier.size(20.dp), tint = colors.primary)
            Column(Modifier.weight(1f)) {
                Text(file.name, style = Aurora.typography.bodySmall, color = colors.textPrimary)
                Text(info, style = Aurora.typography.caption, color = if (problem == null) colors.textSecondary else colors.danger)
            }
        }
        if (ui.slots.onFileRemoved != null) {
            ChatIcon(AuroraIcons.Close, S.ChatRemoveFile.text, Modifier.testTag("remove-draft-file-${file.id}"),
                enabled = ui.canEditFiles) { ui.removeFile(file.id) }
        }
    }
}
