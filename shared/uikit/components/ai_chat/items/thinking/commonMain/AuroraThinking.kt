package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.theme.Aurora

/** Displays only the activity summary supplied by the host. */
@Composable
fun AuroraThinking(
    text: String,
    modifier: Modifier = Modifier,
    title: String = "Thinking",
    streaming: Boolean = false,
    markdown: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    val state = remember { AgentChatState("thinking") }
    val ui = rememberStandaloneChatUi(state, onAction, services)
    val target = MessageTarget(MessagePart.Tool, eventId = "thinking")
    val region = rememberMessageRegion(target.copy(part = MessagePart.Output))
    val anchor = rememberDisclosureTarget()
    var local by remember { mutableStateOf(false) }
    val open = expanded ?: local
    val event = ToolEvent(
        "thinking", title, if (streaming) WorkStatus.Running else WorkStatus.Completed,
        text, if (markdown) OutputKind.Markdown else OutputKind.Text, tool = ToolKind.Reasoning,
    )
    Box(modifier.fillMaxWidth()) {
        WorkEventSlot(motion = null, streamingThought = streaming) {
            ThinkingItem(
                event, ui, open, target, region, fold = null, before = false,
                inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp,
                entrance = null, modifier = anchor.modifier,
            ) {
                anchor.hold()
                if (expanded == null) local = !open
                onExpandedChange?.invoke(!open)
            }
        }
        ChatNotice(ui)
    }
}

@Composable
internal fun ThinkingItem(
    event: ToolEvent, ui: ChatUi, open: Boolean, target: MessageTarget, region: MessageRegion,
    fold: ChatOption?, before: Boolean, inset: Dp, entrance: WorkArrival?, modifier: Modifier,
    toggle: () -> Unit,
) {
    val streaming = event.status == WorkStatus.Running
    val interaction = remember { MutableInteractionSource() }
    val motion = reasoningProgress(open && !streaming)
    val hasBody = event.details.isNotEmpty()
    ToolCallItem(
        event, open, hasBody && !streaming, interaction, target, fold, before,
        after = hasBody, inset, entrance, next = null, motion, modifier, toggle,
    )
    if (streaming) {
        StreamingThought(event, ui, region, inset, entrance)
    } else if (hasBody) {
        ReasoningBody(event, ui, region, fold, open, motion, inset, interaction, toggle)
    }
}

/** Keep the same text origin and type as the two-line preview. Only the body
 * follows the tail, so a long feed never displaces the heading or its marker. */
@Composable
private fun StreamingThought(
    event: ToolEvent, ui: ChatUi, region: MessageRegion, inset: Dp, entrance: WorkArrival?,
) {
    val selected = rememberSelectionState()
    val scroll = rememberScrollState()
    val markdown = event.kind == OutputKind.Markdown
    val gap = Aurora.spacing.small
    val top = if (markdown) Aurora.spacing.extraSmall else 0.dp
    val capped = scroll.maxValue != Int.MAX_VALUE && scroll.maxValue > 0
    AuroraStreamingText(
        text = event.details, streaming = true, markdown = markdown,
        presentation = StreamingTextPresentation.Response,
        modifier = Modifier.workLine().eventInk(entrance)
            .padding(start = inset, end = gap)
            .padding(start = 14.dp + gap, top = top)
            .heightIn(max = 180.dp).testTag("stream-viewport")
            .streamEdges(capped, working = true)
            .verticalScroll(scroll, enabled = false),
    ) { displayed ->
        // Freeze the displayed prefix, even when the transport is ahead of the animation.
        val selecting = selected.selectedTexts.isNotEmpty()
        val held = remember(selecting) { displayed.takeIf { selecting } }
        val prefix = held ?: displayed
        val ink = markdownInk()
        val rendered = remember(prefix, markdown, ink, ui) {
            if (markdown) streamMarkup(prefix, ink) { ui.emit(ChatAction.OpenLink(it)) }
            else AnnotatedString(prefix)
        }
        SelectionContainer(
            state = selected,
            modifier = Modifier.streamContentMotion(scroll, working = true)
                .testTag("stream-list").messageRegion(region, prefix, selected, format = event.kind),
        ) {
            BasicText(rendered, Modifier.fillMaxWidth().streamRow(true).testTag("stream-row-0")
                .onPlaced { region.textCoordinates = it },
                style = Aurora.typography.bodySmall.copy(color = Aurora.colors.chatMetadata, platformStyle = null),
                onTextLayout = { region.textLayout = it })
        }
    }
}
