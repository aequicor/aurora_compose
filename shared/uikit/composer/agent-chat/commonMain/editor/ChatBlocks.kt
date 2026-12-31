@file:Suppress("DEPRECATION")

package ru.aequicor.uikit.chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.rememberDisclosureTarget
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.motion.copyFeedback
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal fun ChatUi.isUserReference(reference: MessageReference): Boolean {
    val source = state.snapshot.messages.firstOrNull { it.id == reference.sourceId }
    return source is UserMessage || (source == null && reference.author == S.ChatYou.text)
}

@Composable
internal fun ReferenceCard(
    reference: MessageReference,
    ui: ChatUi,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onRemove: (() -> Unit)? = null,
) {
    val user = ui.isUserReference(reference)
    if (onRemove == null) {
        AuroraChatReference(reference, modifier, outgoing = user, selected = selected, onFollow = ui::jump)
        return
    }
    var details by remember(reference) { mutableStateOf(false) }
    var expanded by remember(reference) { mutableStateOf(false) }
    val actions = modifier.semantics { onLongClick { details = true; true } }
        .onPreviewKeyEvent {
            if (it.type == KeyEventType.KeyDown && it.key == Key.F10 && it.isShiftPressed) {
                details = true
                true
            } else false
        }
        .pointerInput(reference) {
            awaitEachGesture {
                // awaitFirstDown filters secondary mouse buttons on Desktop.
                var press: PointerEvent
                do { press = awaitPointerEvent(PointerEventPass.Initial) } while (press.type != PointerEventType.Press)
                val down = press.changes.first()
                if (currentEvent.buttons.isSecondaryPressed) {
                    down.consume()
                    details = true
                } else if (down.type != PointerType.Mouse) {
                    val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed || change.isConsumed ||
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                        } while (true)
                        true
                    }
                    if (ended == null) {
                        details = true
                        while (currentEvent.changes.any { it.pressed }) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                }
            }
        }
    ReferenceSurface(reference, actions, outgoing = user, selected = selected, inText = true,
        expanded = expanded, onFollow = { if (it.sourceId == null) details = true else ui.jump(it) })
    if (details) ChatDialog(S.ChatOriginal.text, { details = false }) {
        AuroraChatReference(reference, outgoing = user, expanded = expanded,
            onExpandedChange = { expanded = it; details = false },
            onFollow = { details = false; ui.jump(it) },
            onRemove = { details = false; onRemove() })
    }
}

@Composable
private fun MarkdownTable(block: DocumentBlock, edit: ((Int) -> Unit)?) {
    val rows = remember(block.content) { tableRows(block.content) }
    val colors = Aurora.colors
    val ink = markdownInk()
    val space = Aurora.spacing
    val columns = rows.maxOfOrNull { it.size } ?: return
    val widths = remember(rows) {
        List(columns) { col -> ((rows.maxOfOrNull { it.getOrNull(col)?.length ?: 0 } ?: 0) * 8 + 26).coerceIn(112, 240).dp }
    }
    Column(Modifier.horizontalScroll(rememberScrollState()).testTag("chat-table")) {
        rows.forEachIndexed { rowIndex, row ->
            Row(Modifier.background(if (rowIndex == 0) colors.primaryContainer.copy(alpha = .5f) else colors.surfaceContainer)) {
                repeat(columns) { col ->
                    val source = row.getOrNull(col).orEmpty()
                    val rendered = remember(source, ink) { MarkdownProjection(parseDocument(source), ink).rendered }
                    val cellModifier = if (edit == null) Modifier else Modifier.auroraClickable(Aurora.shapes.extraSmall) {
                        val line = if (rowIndex == 0) 0 else rowIndex + 1
                        val rawRows = block.content.lines()
                        val offset = rawRows.take(line).sumOf { it.length + 1 }
                        val original = rawRows.getOrNull(line).orEmpty()
                        var position = 0
                        for (i in 0..col) {
                            val token = row.getOrNull(i).orEmpty()
                            val start = original.indexOf(token, position).coerceAtLeast(0)
                            position = if (i == col) start else start + token.length
                        }
                        edit(block.range.min + offset + position)
                    }
                    Text(rendered, Modifier.width(widths[col]).then(cellModifier).padding(space.small),
                        color = colors.textPrimary, style = Aurora.typography.bodySmall,
                        fontWeight = if (rowIndex == 0) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            Box(Modifier.width(widths.sumOf { it.value.toInt() }.dp).height(1.dp).background(colors.border))
        }
    }
}

@Composable
internal fun DocumentCard(
    block: DocumentBlock,
    diagrams: DiagramRenderer?,
    edit: ((Int) -> Unit)? = null,
) {
    val space = Aurora.spacing
    val shape = Aurora.shapes.small
    val clipboard = LocalClipboardManager.current
    var source by remember(block) { mutableStateOf(false) }
    val toggle = rememberDisclosureTarget()
    val diagram = block.kind == BlockKind.Diagram
    val table = block.kind == BlockKind.Table
    val selected = rememberSelectionState()
    val code = rememberMessageRegion(LocalMessageTarget.current.copy(part = MessagePart.Code, blockStart = block.range.min))
    val label = when {
        table -> S.ChatTable.text
        block.language.isNotEmpty() -> block.language
        else -> S.CodeTab.text
    }
    ChatCodeFrame(
        label = label,
        modifier = Modifier.clip(shape).messageRegion(code, block.content, selected,
            format = if (block.language.isDiffLanguage()) OutputKind.Diff else OutputKind.Code)
            .testTag("chat-block-${block.kind}"),
        maxHeight = if (edit == null) 280.dp else 118.dp,
        actions = {
            if (edit != null) return@ChatCodeFrame
            if (table || diagram && diagrams != null) TranscriptAction(
                if (source) AuroraIcons.Eye else AuroraIcons.Code,
                if (source) S.ChatPreview.text else S.ChatSource.text,
                modifier = toggle.modifier.testTag("block-source"),
            ) {
                toggle.hold()
                source = !source
            }
            var copies by remember(block) { mutableIntStateOf(0) }
            val owner = LocalMessageInteraction.current
            val copy = owner?.let { rememberMessageCopy(it.ui) { copies++ } }
            ChatCodeCopyButton(block.content, copies) {
                if (copy != null) {
                    copy.source(block.content)
                } else if (runCatching { clipboard.setText(AnnotatedString(block.content)) }.isSuccess) copies++
            }

        },
    ) {
        when {
            !source && table -> MarkdownTable(block, edit)
            !source && diagram && diagrams != null && block.closed -> Diagram(block, diagrams, edit)
            else -> HighlightedCode(block.content, block.language, Modifier.padding(space.small).then(
                if (edit != null) Modifier.auroraClickable(shape) { edit(block.range.min + block.contentStart()) }
                else Modifier,
            ), selected, code)
        }
    }

}

private fun DocumentBlock.contentStart(): Int =
    if (kind == BlockKind.Table) 0 else (language.length + 4).coerceAtMost(range.length)

@Composable
private fun Diagram(block: DocumentBlock, renderer: DiagramRenderer, edit: ((Int) -> Unit)?) {
    var retry by remember { mutableIntStateOf(0) }
    val result by produceState<Result<ImageBitmap>?>(null, block, renderer, retry) {
        value = null
        value = try {
            Result.success(renderer.render(block.language, block.content))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    val bitmap = result?.getOrNull()
    when {
        bitmap != null -> Image(bitmap, S.ChatDiagram.text, Modifier.fillMaxWidth().heightIn(max = 270.dp)
            .then(if (edit != null) Modifier.auroraClickable(Aurora.shapes.small) {
                edit(block.range.min + block.contentStart())
            } else Modifier))
        result == null -> Text(S.ChatLoading.text, Modifier.padding(Aurora.spacing.small), color = Aurora.colors.textTertiary)
        else -> Column(Modifier.padding(Aurora.spacing.small)) {
            Text(S.ChatDiagramError.text, color = Aurora.colors.danger, style = Aurora.typography.bodySmall)
            InlineAction(S.ChatRetry.text) { retry++ }
            HighlightedCode(block.content, block.language)
        }
    }
}
