@file:Suppress("DEPRECATION")
@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.revealResponseWords
import ru.aequicor.uikit.motion.promptTextResize
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt
import ru.aequicor.uikit.primitives.AuroraTextInput
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.AuroraStrings as S

@Composable
internal fun ChatEditor(ui: ChatUi, modifier: Modifier, textLimit: Dp) {
    val state = ui.state
    val draft = state.draft
    val document = remember(draft.text, draft.quotes) { parseDocument(draft.text, draft.quotes) }
    // A programmatic replacement (send, undo, quote) ends the old IME session.
    var composing by remember { mutableStateOf<TextFieldValue?>(null) }
    var recordedComposition by remember { mutableStateOf(false) }
    val value = composing?.takeIf { it.text == draft.text && it.selection == draft.selection }
        ?: TextFieldValue(draft.text, draft.selection)
    if (composing != null && value.composition == null) SideEffect {
        composing = null
        recordedComposition = false
    }
    var focused by remember { mutableStateOf(false) }
    var enterDown by remember { mutableStateOf(false) }
    var closedBlock by remember(draft.text) { mutableStateOf<DocumentBlock?>(null) }
    val activeBlock = document.blockAt(value.selection.end)?.takeIf {
        it.kind != BlockKind.Reference && focused && closedBlock != it
    }
    var cursor by remember { mutableStateOf(Rect.Zero) }
    var selectedLine by remember { mutableStateOf<Rect?>(null) }
    val formatting = remember(value.text, value.selection) { ChatMenuState() }
    var hideFormat by remember(formatting, focused) { mutableStateOf(false) }
    val canFormat = !value.selection.collapsed && value.composition == null &&
        (draft.quotes.isEmpty() || QuoteMarker !in value.text.substring(value.selection.min, value.selection.max))
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }
    val placeholder = S.ChatMessage.text
    val style = promptTextStyle()
    val clipboard = LocalClipboardManager.current
    val quoteEditor = remember(ui) { QuoteEditing(ui) }
    val draftClipboard = rememberDraftClipboard(ui, draft)
    val sources = ui.services.completions
    val triggers = remember(sources) { sources.flatMap { it.triggers }.toSet() }
    val query = remember(state.chatId, value, triggers, focused) {
        if (focused) findCompletion(state.chatId, value, triggers) else null
    }
    val source = query?.let { q -> sources.firstOrNull { q.trigger in it.triggers } }
    val attachments = state.snapshot.capabilities.attachments
    var dismissed by remember(query, source, draft.text) { mutableStateOf(false) }
    val suggestions = if (dismissed || query == null || source == null) null else {
        remember(ui, query, source, triggers, draft.text, attachments) {
            Suggestions(query, source, attachments, { dismissed = true }) { item ->
                // The host can change the selection between a key event and recomposition.
                val before = state.draft
                val current = TextFieldValue(before.text, before.selection)
                if (!dismissed && focused && composing == null && before.text == draft.text &&
                    findCompletion(state.chatId, current, triggers) == query &&
                    (item.action !is CompletionAction.Attach || state.snapshot.capabilities.attachments)
                ) {
                    dismissed = true
                    val next = item.insertInto(before, query.range)
                    state.editDraft(if (item.action is CompletionAction.Attach) next.copy(files = before.files) else next)
                    when (val action = item.action) {
                        is CompletionAction.Attach -> state.attach(action.file)
                        is CompletionAction.Custom -> ui.emit(ChatAction.Completion(state.chatId, item))
                        else -> Unit
                    }
                    ui.focusInput()
                }
            }
        }
    }

    LaunchedEffect(cursor, focused, viewport) {
        if (focused && viewport > 0) {
            val end = cursor.bottom.roundToInt()
            val top = cursor.top.roundToInt()
            when {
                end > scroll.value + viewport -> scroll.scrollTo(end - viewport)
                top < scroll.value -> scroll.scrollTo(top)
            }
        }
    }

    fun key(event: KeyEvent): Boolean {
        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
        if (event.type == KeyEventType.KeyUp && enter) {
            val consumed = enterDown
            enterDown = false
            return consumed
        }
        if (event.type != KeyEventType.KeyDown || composing != null) return false
        if (enter) {
            if (enterDown) return true
            enterDown = true
        }
        if (!dismissed && suggestions?.handle(event) == true) return true
        if (canFormat && event.key == Key.F10 && event.isShiftPressed) {
            hideFormat = false
            formatting.show()
            return true
        }
        if (canFormat && event.key == Key.Escape && !hideFormat) {
            hideFormat = true
            return true
        }
        if (event.isCtrlPressed || event.isMetaPressed) {
            when (event.key) {
                Key.A -> if (state.draft.quotes.isNotEmpty()) {
                    val current = state.draft
                    state.editDraft(current.copy(selection = TextRange(0, current.text.length)))
                    return true
                }
                Key.C, Key.X -> if (draftClipboard.copySelection(event.key == Key.X)) return true
                Key.Z -> { if (event.isShiftPressed) state.redo() else state.undo(); return true }
                Key.Y -> { state.redo(); return true }
                Key.V -> {
                    val paste = ui.services.files?.paste
                    if (paste != null && state.snapshot.capabilities.attachments && clipboard.getText() == null) {
                        ui.importFiles(paste)
                        return true
                    }
                }
                else -> Unit
            }
        }
        if (enter) {
            if (event.isShiftPressed || event.isCtrlPressed || event.isAltPressed) state.editDraft(state.draft.newLine())
            else if (!event.isMetaPressed) ui.send()
            return true
        }
        if (event.key == Key.Escape) {
            if (activeBlock != null) { closedBlock = activeBlock; return true }
            if (draft.editingId != null || draft.replyTo != null) {
                state.editDraft(draft.copy(editingId = null, replyTo = null))
                return true
            }
        }
        if (event.key == Key.F2 && document.blockAt(value.selection.end) != null) {
            closedBlock = null
            return true
        }
        return quoteEditor.key(event)
    }

    var lines by remember { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier.then(EditorViewport).promptTextResize { lines }.heightIn(max = textLimit)
        .onSizeChanged { viewport = it.height }) {
        // Keep a stable gutter so the scrollbar never changes wrapping or covers the caret.
        Box(Modifier.fillMaxWidth().padding(end = Aurora.spacing.small).verticalScroll(scroll)) {
            DocumentLayout(
                value, document, draft.quotes, active = value.selection.takeIf { focused }, activeBlock = activeBlock,
                ui = ui, onEditBlock = { at ->
                    closedBlock = null
                    state.editDraft(draft.copy(selection = TextRange(at.coerceIn(0, draft.text.length))))
                    ui.focusInput()
                },
                onCursor = { caret, line -> cursor = caret; selectedLine = line },
                quoteEditor = quoteEditor.takeIf { draft.quotes.isNotEmpty() },
                modifier = Modifier.fillMaxWidth(),
            ) { projection, onLayout ->
                CompositionLocalProvider(LocalClipboard provides draftClipboard) {
                    AuroraTextInput(
                        value, edit@{ next ->
                            val before = state.draft
                            // On blur Foundation can still collapse the selection of its last
                            // rendered value after a deletion, undo or send.
                            if (next.text == value.text && before.text != value.text) return@edit
                            val input = if (next.text == before.text && before.quotes.isNotEmpty())
                                next.copy(selection = quoteEditor.fieldEdit(next.selection, before.selection)) else next
                            val (edited, composition) = before.editField(input)
                            state.editDraft(edited, record = !recordedComposition)
                            if (edited.selection != before.selection) closedBlock = null
                            composing = composition?.let {
                                TextFieldValue(edited.text, edited.selection, it)
                            }
                            recordedComposition = composing != null && (recordedComposition || before.text != edited.text)
                        },
                        modifier = Modifier.focusRequester(ui.input)
                            .onFocusChanged {
                                focused = it.isFocused
                                if (!focused) {
                                    enterDown = false
                                    composing = null
                                    recordedComposition = false
                                }
                            }
                            .onPreviewKeyEvent(::key).testTag("chat-input")
                            .then(if (draft.quotes.isNotEmpty() && !value.selection.collapsed)
                                quoteEditor.selectionMask() else Modifier),
                        label = placeholder, singleLine = false, maxLines = Int.MAX_VALUE,
                        textStyle = style, border = FieldBorder.None,
                        transformation = projection, onTextLayout = { lines = it; onLayout(it) },
                        showCursor = draft.text.quoteAt(value.selection.end) == null,
                    ) { _, editor ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            if (draft.text.isEmpty()) Text(placeholder, style = style, color = Aurora.colors.textTertiary)
                            editor()
                        }
                    }
                }
            }
        }
        PromptScrollbar(scroll)
        if (canFormat && !hideFormat && (focused || formatting.open)) {
            val line = selectedLine?.translate(0f, -scroll.value.toFloat())
            if (line != null && line.bottom > 0 && line.top < viewport) {
                SelectionFormatMenu(ui, line, formatting) { hideFormat = true }
            }
        }
        CompletionPopup(suggestions, IntOffset(cursor.left.roundToInt(), cursor.top.roundToInt() - scroll.value))
    }
}

// Foundation reports the caret in the final layout while the island is still growing.
// Scroll the document locally and only reveal the current viewport to the outer page.
private object EditorViewport : ModifierNodeElement<EditorViewportNode>() {
    override fun create() = EditorViewportNode()
    override fun update(node: EditorViewportNode) = Unit
    override fun equals(other: Any?) = other === this
    override fun hashCode() = 31
}

private class EditorViewportNode : Modifier.Node(), BringIntoViewModifierNode {
    override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) {
        if (childCoordinates.isAttached && boundsProvider() != null) bringIntoView()
    }
}

@Composable
private fun promptTextStyle() = messageStyle().let { style ->
    style.copy(
        letterSpacing = if (ru.aequicor.getPlatform().usesTouchLayout) style.letterSpacing else (-.2).sp,
        lineHeightStyle = style.lineHeightStyle?.copy(
            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Proportional),
    )
}

/** Same glyphs as the editor, with native text selection and no editable-field width floor. */
@Composable
internal fun ReadDocument(
    content: ChatDraft,
    ui: ChatUi,
    modifier: Modifier = Modifier,
    onLayout: (TextLayoutResult) -> Unit = {},
    selection: SelectionState = rememberSelectionState(),
    style: androidx.compose.ui.text.TextStyle = messageStyle(),
) {
    val document = remember(content.text, content.quotes) { parseDocument(content.text, content.quotes) }
    val ink = markdownInk()
    val projection = remember(document, ink) { MarkdownProjection(document, ink) }
    @Composable
    fun paragraph(view: MarkdownProjection, onMeasure: (TextLayoutResult) -> Unit) {
        var layout: TextLayoutResult? by remember { mutableStateOf(null) }
        val links = remember(view, document) { messageLinks(document, view) }
        val linkColor = Aurora.colors.chatLink
        val displayed = remember(view, links, linkColor) {
            if (links.isEmpty()) view.rendered else buildAnnotatedString {
                append(view.rendered)
                for (link in links) addStyle(SpanStyle(color = linkColor), link.start, link.end)
            }
        }
        val input = if (links.isEmpty()) Modifier else Modifier.messageLinks(links, { layout }) {
            ui.emit(ChatAction.OpenLink(it))
        }
        val reveal = input.revealResponseWords(displayed.text, LocalResponseWordLayout.current) { layout }
        BasicText(displayed, reveal, style = style, onTextLayout = {
            layout = it
            onMeasure(it)
            onLayout(it)
        })
    }
    SelectionContainer(state = selection, modifier = modifier) {
        if (document.blocks.isEmpty()) paragraph(projection) {}
        else DocumentLayout(TextFieldValue(content.text), document, content.quotes, null, null, ui) { view, measured ->
            paragraph(view, measured)
        }
    }
}

/**
 * Measure blocks in the same pass as their text. A reserved paragraph holds each block's height,
 * so a new quote or an image finishing its load cannot paint over the line below it.
 */
@Composable
private fun DocumentLayout(
    value: TextFieldValue,
    document: MarkdownDocument,
    quotes: List<MessageReference>,
    active: TextRange?,
    activeBlock: DocumentBlock?,
    ui: ChatUi,
    modifier: Modifier = Modifier,
    onEditBlock: ((Int) -> Unit)? = null,
    onCursor: ((Rect, Rect?) -> Unit)? = null,
    quoteEditor: QuoteEditing? = null,
    field: @Composable (MarkdownProjection, (TextLayoutResult) -> Unit) -> Unit,
) {
    val ink = markdownInk()
    val blocks = document.blocks.filter { it != activeBlock && (it.closed || onEditBlock == null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val selection = value.selection
    val spacing = Aurora.spacing
    val style = promptTextStyle()
    val density = LocalDensity.current
    val metrics = if (quoteEditor == null) null else {
        val measurer = rememberTextMeasurer()
        remember(measurer, style, density) {
            val space = measurer.measure("\u00A0", style)
            space.multiParagraph.maxIntrinsicWidth.coerceAtLeast(1f) to space.getCursorRect(0).height.roundToInt()
        }
    }
    val gestures = quoteEditor?.gestures() ?: Modifier
    SubcomposeLayout(modifier.then(gestures)) { constraints ->
        val inset = 3.dp.roundToPx()
        val start = spacing.extraSmall.roundToPx().coerceAtMost(constraints.maxWidth / 8)
        val end = (spacing.large + spacing.extraSmall).roundToPx().coerceAtMost(constraints.maxWidth / 4)
        val marker = metrics?.let {
            "\u00A0".repeat(((constraints.maxWidth - 2 * start) / it.first).toInt().coerceIn(1, 10_000))
        }
        val available = (constraints.maxWidth - 2 * inset).coerceAtLeast(1)
        val widgetConstraints = Constraints(minWidth = available, maxWidth = available)
        val widgets = blocks.mapIndexed { index, block ->
            val reference = block.referenceIndex?.let { quotes.getOrNull(it) }
            val editable = reference != null && quoteEditor != null
            subcompose(index) {
                key(block.content, block.kind, block.referenceIndex) {
                    when {
                        reference == null -> DocumentCard(block, ui.services.diagrams, onEditBlock)
                        !editable -> ReferenceCard(reference, ui)
                        else -> QuoteRow(
                            start.toDp(), end.toDp(), checkNotNull(metrics).second.toDp(), block.range.min,
                            active?.end?.takeIf { active.collapsed && it in block.range.min..block.range.max },
                        ) {
                            ReferenceCard(reference, ui,
                                selected = selection.min < block.range.max && selection.max > block.range.min,
                                onRemove = {
                                    if (ui.state.draft.text == document.source && ui.state.draft.quotes == quotes) {
                                        ui.state.editDraft(ui.state.draft.replace(block.range, ""))
                                        ui.focusInput()
                                    }
                                })
                        }
                    }
                }
            }.single().measure(if (editable) Constraints.fixedWidth(constraints.maxWidth) else widgetConstraints)
        }
        val heights = blocks.indices.associate { index ->
            blocks[index] to (widgets[index].height + 2 * inset).toSp()
        }
        val editor = subcompose("text") {
            val projection = remember(document, ink, active, heights, marker) {
                MarkdownProjection(document, ink, active, heights, marker)
            }
            field(projection) { layout = it }
            val result = layout
            if (onCursor != null && result != null && result.layoutInput.text.text == projection.rendered.text) {
                val view = if (metrics == null) null else remember(document, projection, result, start, end, inset, metrics) {
                    QuoteLayout(document.source, projection, result, document.blocks, start, constraints.maxWidth - end,
                        inset, metrics.second)
                }
                val caret = view?.cursor(selection.end) ?: result.getCursorRect(projection.originalToTransformed(selection.end))
                // Anchor to the selected fragment on the active line, in rendered Markdown coordinates.
                val line = if (selection.collapsed) null else {
                    val left = projection.originalToTransformed(selection.min)
                    val right = projection.originalToTransformed(selection.max)
                    if (left >= right) null else {
                        val index = result.getLineForOffset(if (selection.reversed) left else right - 1)
                        val startOffset = maxOf(left, result.getLineStart(index))
                        val endOffset = minOf(right, result.getLineEnd(index))
                        if (startOffset >= endOffset) null else result.getPathForRange(startOffset, endOffset).getBounds()
                    }
                }
                SideEffect {
                    quoteEditor?.layout = view
                    onCursor(caret, line)
                }
            }
        }.single().measure(constraints)
        val width = if (widgets.isNotEmpty()) constraints.maxWidth else editor.width
        val projection = if (widgets.isEmpty()) null else MarkdownProjection(document, ink, active, heights, marker)
        layout(width, editor.height) {
            editor.place(0, 0)
            val measured = layout
            if (measured != null && projection != null && measured.layoutInput.text.text == projection.rendered.text) {
                widgets.forEachIndexed { index, placeable ->
                    val offset = projection.originalToTransformed(blocks[index].range.min)
                    val top = measured.getLineTop(measured.getLineForOffset(offset)).roundToInt()
                    placeable.place(if (placeable.width == width) 0 else inset, top + inset, 1f)
                }
            }
        }
    }
}
