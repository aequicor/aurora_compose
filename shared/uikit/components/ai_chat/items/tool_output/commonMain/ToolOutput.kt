package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** The formatted output and attachments from one tool call. */
@Composable
fun AuroraToolOutput(
    event: ToolEvent,
    modifier: Modifier = Modifier,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    key(event.id) {
        val state = remember { AgentChatState("tool-output") }
        val ui = rememberStandaloneChatUi(state, onAction, services)
        val target = MessageTarget(MessagePart.Output, "output", event.id)
        val colors = Aurora.colors
        val type = when (event.tool) {
            ToolKind.File, ToolKind.Read -> S.ChatToolFile
            ToolKind.Edit -> S.ChatToolEdit
            ToolKind.Delete -> S.ChatToolDelete
            ToolKind.Move -> S.ChatToolMove
            ToolKind.Search -> S.ChatToolSearch
            ToolKind.Reasoning -> S.ChatToolReason
            ToolKind.Command -> S.ChatToolCommand
            ToolKind.Call -> S.ChatTool
        }
        Box(modifier.smoothContentSize().fillMaxWidth()) {
            ToolOutputBody(
                event, ui, target, rememberMessageRegion(target), null, type.text,
                Aurora.typography.label.copy(color = colors.chatInk, fontWeight = FontWeight.Normal, platformStyle = null),
                Aurora.typography.caption.copy(color = colors.chatMetadata, platformStyle = null),
                Aurora.typography.bodySmall.copy(color = colors.chatMetadata, platformStyle = null),
                inset = 0.dp, endInset = 0.dp,
            )
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

@Composable
internal fun ToolOutputBody(
    event: ToolEvent,
    ui: ChatUi,
    resultTarget: MessageTarget,
    resultRegion: MessageRegion,
    fold: ChatOption?,
    toolLabel: String,
    style: TextStyle,
    meta: TextStyle,
    operation: TextStyle,
    inset: Dp,
    endInset: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val selected = key(event.id, event.kind) { rememberSelectionState() }
    val command = event.command?.takeIf { it.isNotBlank() }
    val hasText = event.details.isNotBlank()
    CompositionLocalProvider(LocalMessageTarget provides resultTarget) {
        Column(modifier.fillMaxWidth().testTag("tool-output-${event.id}")
            .padding(start = inset, end = endInset)
            .clip(Aurora.shapes.small)
            .messageRegion(resultRegion, event.details.ifBlank { command ?: event.title }, selected, fold,
                format = event.kind)
            .background(colors.chatWorkSurface, Aurora.shapes.small).border(1.dp, colors.chatDivider, Aurora.shapes.small)
            .padding(start = space.small, end = space.extraSmall, top = space.extraSmall, bottom = space.small)) {
            Row(Modifier.fillMaxWidth().drawBehind {
                drawRect(colors.chatDivider, topLeft = Offset(0f, size.height - 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
            }, verticalAlignment = Alignment.CenterVertically) {
                val operationTitle = if (event.tool == ToolKind.Read) S.ChatToolFile.text else toolLabel
                BasicText("$operationTitle: ${command ?: event.title}", Modifier.weight(1f).padding(end = space.small), style = meta)
                WorkCopyButton(event, ui)
            }
            if (!hasText && command == null && event.files.isEmpty()) {
                BasicText(S.ChatNoData.text, style = operation)
            }
            if (hasText) when (event.kind) {
                OutputKind.Text -> SelectionContainer(state = selected) {
                    BasicText(event.details, Modifier.onPlaced { resultRegion.textCoordinates = it },
                        style = style, onTextLayout = { resultRegion.textLayout = it })
                }
                OutputKind.Markdown -> AuroraStreamingText(
                    text = event.details.sanitizedText(),
                    streaming = event.status == WorkStatus.Running,
                    presentation = StreamingTextPresentation.Response,
                ) { text ->
                    ReadDocument(ChatDraft(text), ui,
                        Modifier.onPlaced { resultRegion.textCoordinates = it },
                        selection = selected, onLayout = { resultRegion.textLayout = it })
                }
                OutputKind.Code -> HighlightedCode(event.details, selection = selected, region = resultRegion)
                OutputKind.Diff -> HighlightedCode(event.details, "diff", selection = selected, region = resultRegion)
            }
            event.files.forEach { FileTile(it, ui, draft = false, result = true) }
        }
    }
}
