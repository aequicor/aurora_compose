package ru.aequicor.uikit.components.ai_chat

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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.icons.AuroraIcons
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
            Composer(ui, maxWidth < 380.dp || maxHeight < 380.dp, viewport.fillMaxWidth())
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

@Composable
internal fun Composer(ui: ChatUi, compact: Boolean, modifier: Modifier = Modifier) {
    val state = ui.state
    val snapshot = state.snapshot
    val draft = state.draft
    val colors = Aurora.colors
    val space = Aurora.spacing
    val touch = getPlatform().usesTouchLayout
    val shape = if (touch) Aurora.shapes.extraLarge else Aurora.shapes.large
    val busy = snapshot.turn != null
    val enabled = if (busy) snapshot.canStop else snapshot.canSend && !ui.importing && ui.review.isEmpty()
    val reveal = remember { BringIntoViewRequester() }
    val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(keyboardHeight, editing) {
        if (editing && keyboardHeight > 0) {
            withFrameNanos { }
            reveal.bringIntoView()
        }
    }
    val caption = when {
        ui.importing -> S.ChatLoading.text
        snapshot.stopError != null -> snapshot.stopError
        snapshot.activity == ChatActivity.Sending -> S.ChatSending.text
        snapshot.activity == ChatActivity.Stopping -> S.ChatStopping.text
        snapshot.activity == ChatActivity.Waiting -> S.ChatWait.text
        snapshot.activity == ChatActivity.Running -> S.ChatWorking.text
        else -> null
    }
    val rim = if (colors.isDark) colors.textPrimary.copy(alpha = .10f) else colors.surfaceContainer.copy(alpha = .74f)
    Column(
        modifier.bringIntoViewRequester(reveal)
            .chatIsland(shape, rim = rim.compositeOver(colors.chatComposer), raised = true)
            .testTag("chat-composer").promptResize().verticalScroll(rememberScrollState())
            .padding(horizontal = if (touch) 6.dp else 9.dp, vertical = if (touch) 4.dp else 9.dp),
        verticalArrangement = Arrangement.spacedBy(space.extraSmall),
    ) {
        val original = draft.editingId?.let { id -> snapshot.messages.find { it.id == id } }
        if (original != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                InlineAction(S.ChatBasedOn.text, Modifier.weight(1f)) {
                    ui.jump(MessageReference(original.id, original.text))
                }
                ChatIcon(AuroraIcons.Close, S.ChatCancel.text) { state.editDraft(draft.copy(editingId = null)) }
            }
        }
        if (draft.files.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().heightIn(max = 126.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                for (file in draft.files) key(file.id) { FileTile(file, ui, draft = true) }
            }
        }
        draft.replyTo?.let { ref ->
            ReferenceCard(ref, ui, onRemove = { state.editDraft(draft.copy(replyTo = null)) })
        }
        if (caption != null) {
            Text(caption, Modifier.padding(horizontal = space.small).semantics { liveRegion = LiveRegionMode.Polite },
                style = Aurora.typography.caption, color = if (snapshot.stopError != null) colors.danger else colors.textTertiary)
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = if (touch) Alignment.CenterVertically else Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(if (compact) space.extraSmall else space.small)) {
            if (snapshot.capabilities.attachments) AttachmentControl(ui, Modifier.testTag("chat-attach"))
            ChatEditor(ui, Modifier.weight(1f).onFocusChanged { editing = it.hasFocus }
                .padding(vertical = if (touch) 6.dp else 5.dp))
            ChatIcon(if (busy) ChatIcons.Stop else TranscriptIcons.Send, if (busy) S.ChatStop.text else S.ChatSend.text,
                Modifier.testTag(if (busy) "chat-stop" else "chat-send"), enabled = enabled,
                primary = true, iconSize = 16.dp, size = 32.dp, sendFace = true) {
                if (busy) ui.emit(state.stop()) else ui.send()
            }
        }
    }
}
