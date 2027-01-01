package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.motion.revealResponseWords
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** Standalone output for short results. For a transcript use LazyListScope.auroraToolResult. */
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
        Box(modifier.smoothContentSize().fillMaxWidth()) {
            ToolOutputBody(event, ui, target, null, 0.dp, 0.dp)
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}

@Composable
internal fun ToolOutputBody(
    event: ToolEvent, ui: ChatUi, resultTarget: MessageTarget, fold: ChatOption?, inset: Dp, endInset: Dp,
) {
    Column {
        event.outputBlocks.forEachIndexed { index, block ->
            ToolOutputFragment(event, block, block.body, true, true, ui,
                resultTarget.copy(blockIndex = index), fold, inset, endInset)
        }
    }
}

/** A standalone snippet keeps its own height limit and clipboard callback. */
internal class StandaloneCode(val maxHeight: Dp, val copy: @Composable () -> Unit)

/** The list supplies only this slice. The copy action deliberately receives the complete block. */
@Composable
internal fun ToolOutputFragment(
    event: ToolEvent, block: ToolContent, fragment: String, first: Boolean, last: Boolean,
    ui: ChatUi, target: MessageTarget, fold: ChatOption?, inset: Dp, endInset: Dp,
    code: StandaloneCode? = null,
) {
    val showHeader = event.kind != ToolKind.Think
    val colors = Aurora.colors
    val space = Aurora.spacing
    val filename = event.readCaption
    val caption = when {
        !showHeader || target.blockIndex != 0 || block !is ToolContent.Text || block.path != null -> null
        filename != null -> "${S.ChatToolFile.text}: $filename"
        else -> event.detailLabel?.takeIf(String::isNotBlank)
    }
    val source = if (filename == null) target else target.copy(blockIndex = 1)
    val selected = key(source, block.format) { rememberSelectionState() }
    val region = rememberMessageRegion(source)
    val meta = Aurora.typography.caption.copy(color = colors.chatMetadata, platformStyle = null)
    val command = (block as? ToolContent.Console)?.command?.takeIf { it.isNotBlank() }
    val shape = Aurora.shapes.small
    val square = CornerSize(0.dp)
    val outline = if (shape is CornerBasedShape && !(first && last)) shape.copy(
        topStart = if (first) shape.topStart else square, topEnd = if (first) shape.topEnd else square,
        bottomStart = if (last) shape.bottomStart else square, bottomEnd = if (last) shape.bottomEnd else square,
    ) else shape
    val tag = if (first && target.blockIndex == 0) "tool-output-${event.id}"
        else "tool-fragment-${event.id}-${target.blockIndex}-${target.offset}"
    val panel = Modifier.fillMaxWidth().testTag(tag)
        .padding(start = inset, end = endInset, top = if (first && target.blockIndex > 0) space.small else 0.dp)
        .clip(outline)
        .messageRegion(region, fragment.ifEmpty { command ?: event.title }, selected, fold, format = block.format)
        .background(colors.chatWorkSurface)
    // Adjacent slices share their side rules. Do not draw seams through a long transcript.
    val surface = if (first && last) panel.border(1.dp, colors.chatDivider, outline) else panel.drawBehind {
        val stroke = 1.dp.toPx()
        val x = size.width - stroke / 2
        drawLine(colors.chatDivider, Offset(stroke / 2, 0f), Offset(stroke / 2, size.height), stroke)
        drawLine(colors.chatDivider, Offset(x, 0f), Offset(x, size.height), stroke)
        if (first) drawLine(colors.chatDivider, Offset.Zero, Offset(size.width, 0f), stroke * 2)
        if (last) drawLine(colors.chatDivider, Offset(0f, size.height), Offset(size.width, size.height), stroke * 2)
    }
    CompositionLocalProvider(LocalMessageTarget provides source) {
        val file = first && showHeader && caption == null && (code != null || block is ToolContent.Diff ||
            event.kind == ToolKind.Read || event.kind == ToolKind.Edit)
        val path = if (file) event.filePath(block, event.kind.callAppearance().second.text, target.blockIndex) else null
        val diff = if (file && event.kind != ToolKind.Read) (block as? ToolContent.Diff)?.changes else null
        val fileHeader = path != null || diff != null || code != null
        val commandHeader = showHeader && !file && command != null
        val showCommand = first && commandHeader
        val bodyAction = showHeader && !commandHeader && caption == null
        val captionInset = if (caption == null) 0.dp else space.extraSmall
        // The path owns its leading inset so a drag can start before the first character.
        val pathInset = if (path != null) space.small else 0.dp
        Column(surface.padding(start = space.small - pathInset, end = space.small - captionInset)) {
            if (first && caption != null) {
                OutputCaption(event, caption, block, ui)
            } else if (fileHeader) {
                ToolFileHeader(event, path, diff, target, ui, fallbackLabel = event.title.takeIf { code != null })
            } else if (showCommand) {
                Row(Modifier.fillMaxWidth().padding(top = space.extraSmall), verticalAlignment = Alignment.CenterVertically) {
                    val commandSelection = key(command) { rememberSelectionState() }
                    val commandRegion = rememberMessageRegion(target.copy(part = MessagePart.Code))
                    SelectionContainer(
                        state = commandSelection,
                        modifier = Modifier.weight(1f).padding(end = space.small)
                            .messageRegion(commandRegion, command, commandSelection, fold, format = OutputKind.Code),
                    ) {
                        BasicText(command, Modifier.onPlaced { commandRegion.textCoordinates = it },
                            style = Aurora.typography.code.copy(color = colors.chatInk),
                            onTextLayout = { commandRegion.textLayout = it })
                    }
                    WorkCopyButton(event, ui, block, target.blockIndex)
                }
            }
            if (fileHeader || showCommand) {
                Spacer(Modifier.fillMaxWidth().padding(start = pathInset).height(1.dp).background(colors.chatDivider))
            }
            val top = if (first && caption == null) space.extraSmall else 0.dp
            val bottom = if (last) space.small else 0.dp
            val row = Modifier.fillMaxWidth().padding(start = pathInset, end = captionInset, bottom = bottom)
            @Composable
            fun Body(modifier: Modifier) {
                Column(modifier) {
                    when {
                        block is ToolContent.Image -> OutputImage(block.file, ui)
                        block is ToolContent.File -> FileTile(block.file, ui, draft = false, result = true)
                        first && last && fragment.isBlank() -> if (command == null && (block as? ToolContent.Console)?.exitCode == null) {
                            BasicText(S.ChatNoData.text, style = meta)
                        }
                        event.kind == ToolKind.Think && block is ToolContent.Text -> {
                            val running = last && event.status == WorkStatus.Running
                            AuroraStreamingText(fragment.sanitizedText(), running, markdown = false,
                                presentation = StreamingTextPresentation.Response) { text ->
                                SelectionContainer(state = selected) {
                                    BasicText(text, Modifier.onPlaced { region.textCoordinates = it }
                                        .revealResponseWords(text, running) { region.textLayout },
                                        style = Aurora.typography.label.copy(color = colors.chatInk, fontWeight = FontWeight.Normal),
                                        onTextLayout = { region.textLayout = it })
                                }
                            }
                        }
                        block is ToolContent.Markdown -> AuroraStreamingText(
                            text = fragment.sanitizedText(),
                            streaming = last && event.status == WorkStatus.Running,
                            presentation = StreamingTextPresentation.Response,
                        ) { text ->
                            val reveal = event.kind == ToolKind.Think && last && event.status == WorkStatus.Running
                            CompositionLocalProvider(LocalResponseWordLayout provides reveal) {
                                ReadDocument(ChatDraft(text), ui, Modifier.onPlaced { region.textCoordinates = it },
                                    selection = selected, onLayout = { region.textLayout = it })
                            }
                        }
                        block is ToolContent.Code -> HighlightedCode(fragment, block.language, selection = selected, region = region)
                        block is ToolContent.Diff -> ToolPatch(block, fragment, target, selected, region)
                        else -> SelectionContainer(state = selected) {
                            val style = if (block is ToolContent.Console) Aurora.typography.code else Aurora.typography.label
                            BasicText(fragment, Modifier.onPlaced { region.textCoordinates = it },
                                style = style.copy(color = colors.chatInk, fontWeight = FontWeight.Normal, platformStyle = null),
                                onTextLayout = { region.textLayout = it })
                        }
                    }
                    if (last && block is ToolContent.Console && block.exitCode != null) {
                        BasicText("${S.AiToolOutputExitCode.text} ${block.exitCode}", Modifier.padding(top = space.extraSmall),
                            style = meta.copy(color = if (block.exitCode == 0) colors.chatMetadata else colors.danger))
                    }
                }
            }
            val actionWidth = if (ru.aequicor.getPlatform().usesTouchLayout) 48.dp else 24.dp
            if (code != null) {
                // Copy comes first in Tab order. Keep the top inset inside the scroll clip
                // so the first line's background can extend above its font metrics.
                Box(row) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = top)) { code.copy() }
                    Body(Modifier.fillMaxWidth().padding(end = actionWidth)
                        .heightIn(max = code.maxHeight + top).verticalScroll(rememberScrollState()).padding(top = top))
                }
            } else {
                Row(row.padding(top = top)) {
                    Body(Modifier.weight(1f))
                    if (bodyAction) {
                        if (first) WorkCopyButton(event, ui, block, target.blockIndex)
                        else Spacer(Modifier.width(actionWidth))
                    }
                }
            }
        }
    }
}

/** Draw the rule inside the copy row so hiding its action cannot move the first line. */
@Composable
private fun OutputCaption(event: ToolEvent, text: String, block: ToolContent, ui: ChatUi) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    val style = Aurora.typography.caption.copy(color = colors.chatMetadata, platformStyle = null)
    Row(Modifier.fillMaxWidth().padding(top = space.extraSmall).drawBehind {
        val stroke = 1.dp.toPx()
        val y = size.height - stroke / 2
        drawLine(colors.chatDivider, Offset(0f, y), Offset(size.width, y), stroke)
    }, verticalAlignment = Alignment.CenterVertically) {
        SelectionContainer(Modifier.weight(1f).padding(end = space.small)) {
            BasicText(text, style = style)
        }
        WorkCopyButton(event, ui, block)
    }
}

@Composable
private fun OutputImage(file: ChatFile, ui: ChatUi) {
    val messageId = LocalMessageInteraction.current?.id
    val preview = rememberImage(file)
    Column(Modifier.fillMaxWidth().smoothContentSize()) {
        if (preview != null) {
            val shape = Aurora.shapes.small
            Image(preview, file.description.ifBlank { file.name },
                Modifier.fillMaxWidth().aspectRatio(preview.width.toFloat() / preview.height)
                    .clip(shape).testTag("tool-image-${file.id}").auroraClickable(shape) {
                        ui.openResult(messageId, file)
                    })
        }
        FileTile(if (preview != null) file.copy(preview = preview) else file, ui, draft = false, result = true)
    }
}
