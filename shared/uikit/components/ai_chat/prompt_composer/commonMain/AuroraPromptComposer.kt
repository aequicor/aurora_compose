package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.Image
import ru.aequicor.uikit.primitives.auroraClickable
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
import ru.aequicor.uikit.tokens.AuroraStrings as S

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
            Composer(ui, maxWidth < 380.dp, viewport.fillMaxWidth(), maxHeight)
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

@Composable
internal fun Composer(ui: ChatUi, compact: Boolean, modifier: Modifier, hostHeight: Dp, overlay: Boolean = false) {
    val state = ui.state
    val snapshot = state.snapshot
    val draft = state.draft
    val colors = Aurora.colors
    val space = Aurora.spacing
    val touch = getPlatform().usesTouchLayout
    val size = if (touch) 48.dp else 32.dp
    val gap = if (compact && touch) space.extraSmall else space.small
    val inset = if (touch) space.extraSmall else space.small + 1.dp
    val textLimit = if (hostHeight.value.isFinite()) hostHeight / 2 + 50.dp else 310.dp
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
    val original = draft.editingId?.let { id -> snapshot.messages.find { it.id == id } }
    val hasHeader = files.isNotEmpty() || draft.replyTo != null || original != null || caption != null
    val canAttach = snapshot.capabilities.attachments &&
        (ui.services.files?.pick != null || ui.services.files?.paste != null)
    Row(
        modifier.bringIntoViewRequester(reveal).testTag("chat-composer")
            .promptGlass(overlay).padding(inset),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (canAttach) {
            AttachmentControl(ui, Modifier.testTag("chat-attach"))
        }
        Column(
            Modifier.weight(1f).testTag("prompt-field").heightIn(min = size)
                .verticalScroll(rememberScrollState())
                .padding(start = if (canAttach) 0.dp else space.small),
        ) {
            Column(Modifier.fillMaxWidth().promptResize()
                .padding(top = if (hasHeader) space.extraSmall else 0.dp),
                verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                if (original != null) {
                    ReferenceCard(MessageReference(original.id, original.text, S.ChatBasedOn.text), ui,
                        onRemove = { state.editDraft(draft.copy(editingId = null)) })
                }
                if (files.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 126.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                        for (file in files) key(file.id) { DraftFile(file, ui) }
                    }
                }
                draft.replyTo?.let { ref ->
                    ReferenceCard(ref, ui, onRemove = { state.editDraft(draft.copy(replyTo = null)) })
                }
                if (caption != null) {
                    Text(caption, Modifier.padding(horizontal = space.small).semantics { liveRegion = LiveRegionMode.Polite },
                        style = Aurora.typography.caption, color = if (snapshot.stopError != null) colors.danger else colors.textTertiary)
                }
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

internal class PromptWallpaper(val source: Modifier, val blurred: Modifier)
internal val LocalPromptWallpaper = staticCompositionLocalOf<PromptWallpaper?> { null }
@Composable internal expect fun rememberPromptWallpaper(): PromptWallpaper?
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
    Row(Modifier.fillMaxWidth().background(colors.navigationSelected, shape)
        .testTag("draft-file-${file.id}").auroraClickable(shape) { ui.editFile = file }
        .padding(space.small), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.small)) {
        if (image != null) Image(image, null, Modifier.size(32.dp).clip(shape))
        else Icon(ChatIcons.File, null, Modifier.size(20.dp), tint = colors.primary)
        Column(Modifier.weight(1f)) {
            Text(file.name, style = Aurora.typography.bodySmall, color = colors.textPrimary)
            Text(info, style = Aurora.typography.caption, color = if (problem == null) colors.textSecondary else colors.danger)
        }
    }
}
