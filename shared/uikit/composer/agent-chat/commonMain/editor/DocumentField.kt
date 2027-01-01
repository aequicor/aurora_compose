@file:Suppress("DEPRECATION")
@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.revealResponseWords
import ru.aequicor.uikit.motion.promptTextResize
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import ru.aequicor.uikit.motion.quoteCaretBlink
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt
import ru.aequicor.uikit.primitives.AuroraTextInput
import ru.aequicor.uikit.primitives.LocalFocusNavigation
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal fun ChatEditor(ui: ChatUi, modifier: Modifier, textLimit: Dp, gutter: Dp) {
    var lastRequest by remember(ui) { mutableLongStateOf(0L) }
    val focusRequest = ui.slots.focusRequest
    if (focusRequest != 0L && lastRequest != focusRequest && ui.editable) LaunchedEffect(ui, focusRequest) {
        if (ui.input.requestFocus()) lastRequest = focusRequest
    }
    var autoFocused by remember(ui) { mutableStateOf(false) }
    if (!autoFocused && ui.slots.autoFocus && ui.editable) LaunchedEffect(ui) {
        if (ui.input.requestFocus()) {
            autoFocused = true
            ui.slots.onAutoFocus?.invoke()
        }
    }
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
    val navigation = LocalFocusNavigation.current
    val owner = remember { Any() }
    DisposableEffect(navigation, owner) {
        onDispose { navigation?.textEditorFocus(owner, false) }
    }
    val platform = remember { getPlatform() }
    if (platform.isWeb) {
        val keyboard = LocalSoftwareKeyboardController.current
        val request = ui.menuFocusRequest
        LaunchedEffect(ui, request) {
            if (request == 0) return@LaunchedEffect
            // The popup can return DOM focus to the canvas while Compose
            // still considers the editor focused. Restore its backing input
            // after the menu update, without restarting IME or moving selection.
            withFrameNanos { }
            if (focused && ui.child == null) keyboard?.show()
        }
    }
    var enterDown by remember { mutableStateOf(false) }
    var closedBlock by remember(draft.text) { mutableStateOf<DocumentBlock?>(null) }
    val selectingQuoteDraft = draft.quotes.isNotEmpty() && !value.selection.collapsed
    val activeBlock = document.blockAt(value.selection.end)?.takeIf {
        it.kind != BlockKind.Reference && focused && value.selection.collapsed && closedBlock != it
    }
    var cursor by remember { mutableStateOf(Rect.Zero) }
    var selectedLine by remember { mutableStateOf<Rect?>(null) }
    val formatting = remember(value.text, value.selection) { ChatMenuState() }
    var hideFormat by remember(formatting, focused) { mutableStateOf(false) }
    val canFormat = !value.selection.collapsed && value.composition == null &&
        (draft.quotes.isEmpty() || QuoteMarker !in value.text.substring(value.selection.min, value.selection.max))
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }
    val placeholder = ui.slots.inputLabel ?: S.ChatMessage.text
    val style = promptTextStyle()
    val clipboard = LocalClipboardManager.current
    val quoteEditor = remember(ui, scroll) { QuoteEditing(ui, scroll) }
    val stops = remember(document) { SelectionStops(document) }
    val edgeCaret = if (focused && value.selection.collapsed)
        quoteEditor.edgeCaret(value.text, value.selection.end) else null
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
                        is CompletionAction.Attach -> ui.attach(action.file)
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

    fun editKey(event: DraftKey): Boolean {
        if (event.key == Key.Backspace && event.isAltPressed && !event.isCtrlPressed &&
            !event.isMetaPressed && altBackspaceUndoes) {
            ui.typing.cancel()
            if (event.isShiftPressed) state.redo() else state.undo()
            return true
        }
        return quoteEditor.key(event, stops)
    }
    ObserveDraftKeys(focused && composing == null, draftClipboard, ::editKey)

    fun key(event: KeyEvent): Boolean {
        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
        if (event.type == KeyEventType.KeyUp && enter) {
            val consumed = enterDown
            enterDown = false
            return consumed
        }
        if (event.type != KeyEventType.KeyDown || composing != null) return false
        if (enter) {
            if (event.isMetaPressed || event.isCtrlPressed && event.isAltPressed) return false
            if (!platform.isWeb) {
                if (enterDown) return true
                enterDown = true
            }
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
        event.draftCommand()?.let { ui.applyFormat(it); return true }
        if (event.key == Key.Insert && !event.isAltPressed && !event.isMetaPressed) {
            if (event.isCtrlPressed && !event.isShiftPressed && draftClipboard.copySelection(false)) return true
            if (event.isShiftPressed && !event.isCtrlPressed) {
                val text = clipboard.getText()?.text ?: return false
                state.editDraft(state.draft.replace(state.draft.selection, text))
                return true
            }
        }
        if (event.isCtrlPressed != event.isMetaPressed && !event.isAltPressed) {
            when (event.key) {
                Key.A -> if (!event.isShiftPressed) {
                    val current = state.draft
                    state.editDraft(current.copy(selection = TextRange(0, current.text.length)))
                    return true
                }
                Key.C, Key.X -> if (!event.isShiftPressed && draftClipboard.copySelection(event.key == Key.X)) return true
                Key.Z -> { ui.typing.cancel(); if (event.isShiftPressed) state.redo() else state.undo(); return true }
                Key.Y -> if (!event.isShiftPressed) { ui.typing.cancel(); state.redo(); return true }
                Key.V -> {
                    if (event.isShiftPressed) {
                        // A text-only paste must never trigger the attachment service.
                        val plain = clipboard.getText()?.text ?: return false
                        val current = state.draft
                        state.editDraft(current.replace(current.selection, plain))
                        return true
                    }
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
            else ui.send()
            return true
        }
        if (event.key == Key.Escape && !event.isShiftPressed && !event.isCtrlPressed &&
            !event.isAltPressed && !event.isMetaPressed) {
            ui.typing.cancel()
            if (activeBlock != null) { closedBlock = activeBlock; return true }
            if (draft.editingId != null || draft.replyTo != null) {
                ui.dismissDraftContext()
                return true
            }
        }
        if (event.key == Key.F2 && !event.isMetaPressed && !event.isCtrlPressed && !event.isAltPressed &&
            !event.isShiftPressed && document.blockAt(value.selection.end) != null) {
            closedBlock = null
            return true
        }
        return editKey(DraftKey(event))
    }

    // Android IMEs can consume hardware Undo and restore the object marker as
    // plain text. Give draft shortcuts first refusal, leaving text entry and
    // active composition entirely to the IME.
    val hardware = if (platform.usesTouchLayout) Modifier.onPreInterceptKeyBeforeSoftKeyboard { event ->
        val shortcut = event.isCtrlPressed || event.isMetaPressed || event.isAltPressed
        val editingObject = state.draft.quotes.isNotEmpty() && when (event.key) {
            Key.Backspace, Key.Delete, Key.NumPadDelete, Key.DirectionLeft, Key.DirectionRight,
            Key.DirectionUp, Key.DirectionDown, Key.MoveHome, Key.MoveEnd -> true
            else -> false
        }
        (shortcut || editingObject) && key(event)
    } else Modifier

    var lines by remember { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier.testTag("chat-editor-viewport").then(EditorViewport).promptTextResize { lines }.heightIn(max = textLimit)
        .onSizeChanged { viewport = it.height }) {
        // Keep a stable gutter so the scrollbar never changes wrapping or covers the caret.
        Box(Modifier.fillMaxWidth().padding(end = gutter).verticalScroll(scroll)) {
            DocumentLayout(
                value, document, draft.quotes,
                active = value.selection.takeIf { focused && quoteEditor.showMarkup(value.text, it) },
                activeBlock = activeBlock,
                ui = ui, onEditBlock = { at ->
                    closedBlock = null
                    state.editDraft(draft.copy(selection = TextRange(at.coerceIn(0, draft.text.length))))
                    ui.focusInput()
                },
                onCursor = { caret, line -> cursor = caret; selectedLine = line },
                quoteEditor = quoteEditor,
                modifier = Modifier.fillMaxWidth(),
            ) { projection, onLayout ->
                // Keep the system handles, IME and semantics. The native range painter also
                // shades the invisible marker run, which extends underneath the inline object.
                val selection = LocalTextSelectionColors.current
                val fieldSelection = if (selectingQuoteDraft) remember(selection) {
                    TextSelectionColors(selection.handleColor, Color.Transparent)
                } else selection
                CompositionLocalProvider(
                    LocalClipboard provides draftClipboard,
                    LocalTextSelectionColors provides fieldSelection,
                ) {
                    AuroraTextInput(
                        value, edit@{ next ->
                            val before = state.draft
                            // On blur Foundation can still collapse the selection of its last
                            // rendered value after a deletion, undo or send.
                            if (next.text == value.text && before.text != value.text) return@edit
                            // A draft action can blur the field before it runs.
                            // Preserve the range until the press or popup finishes.
                            if (next.text == before.text && next.selection.collapsed && !before.selection.collapsed &&
                                (ui.protectingDraftSelection || formatting.open || !focused)) return@edit
                            val input = if (next.text == before.text)
                                next.copy(selection = quoteEditor.fieldEdit(next.selection, before.selection)) else next
                            val (edited, composition) = ui.typing.edit(before, input)
                            state.editDraft(edited, record = !recordedComposition)
                            if (edited.selection != before.selection) closedBlock = null
                            composing = composition?.let {
                                TextFieldValue(edited.text, edited.selection, it)
                            }
                            recordedComposition = composing != null && (recordedComposition || before.text != edited.text)
                        },
                        enabled = state.snapshot.capabilities.inputEnabled,
                        modifier = Modifier.focusRequester(ui.input)
                            .onFocusChanged {
                                focused = it.isFocused
                                navigation?.textEditorFocus(owner, focused)
                                if (!focused) {
                                    enterDown = false
                                    composing = null
                                    recordedComposition = false
                                }
                            }
                            .then(hardware).onPreviewKeyEvent(::key).testTag("chat-input")
                            .then(if (selectingQuoteDraft) quoteEditor.highlight(value.selection,
                                selection.backgroundColor.compositeOver(Aurora.colors.chatComposer))
                                else Modifier),
                        label = placeholder, singleLine = false, maxLines = Int.MAX_VALUE,
                        textStyle = style, border = FieldBorder.None,
                        transformation = projection, onTextLayout = { lines = it; onLayout(it) },
                        showCursor = edgeCaret == null && draft.text.quoteAt(value.selection.end) == null,
                    ) { _, editor ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            if (draft.text.isEmpty()) Text(placeholder, style = style, color = Aurora.colors.textTertiary)
                            editor()
                            if (edgeCaret != null) {
                                val ink = Aurora.colors.textPrimary
                                Spacer(Modifier.matchParentSize().quoteCaretBlink(value.selection.end).drawBehind {
                                    val x = edgeCaret.left.coerceIn(0f, (size.width - 1.dp.toPx()).coerceAtLeast(0f))
                                    drawLine(ink, Offset(x, edgeCaret.top), Offset(x, edgeCaret.bottom), 1.dp.toPx())
                                })
                            }
                        }
                    }
                }
            }
        }
        PromptScrollbar(scroll, gutter)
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
    results: InlineResults? = null,
) {
    val document = results?.document ?: remember(content.text, content.quotes) {
        parseDocument(content.text, content.quotes)
    }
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
        else DocumentLayout(
            TextFieldValue(content.text), document, content.quotes, null, null, ui,
            previews = results?.previews.orEmpty(),
        ) { view, measured -> paragraph(view, measured) }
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
    previews: Map<DocumentBlock, List<ChatFile>> = emptyMap(),
    field: @Composable (MarkdownProjection, (TextLayoutResult) -> Unit) -> Unit,
) {
    val ink = markdownInk()
    val blocks = document.blocks.filter { it != activeBlock && (it.closed || onEditBlock == null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val selection = value.selection
    val spacing = Aurora.spacing
    val style = promptTextStyle()
    val density = LocalDensity.current
    val metrics = if (quoteEditor == null || quotes.isEmpty()) null else {
        val measurer = rememberTextMeasurer()
        remember(measurer, style, density) {
            val space = measurer.measure("\u00A0", style)
            space.multiParagraph.maxIntrinsicWidth.coerceAtLeast(1f) to
                measurer.measure("M", style).getCursorRect(0).height.roundToInt()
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
            val artifacts = previews[block]
            subcompose(if (artifacts == null) index else block.kind to block.content) {
                key(block.content, block.kind, block.referenceIndex) {
                    when {
                        artifacts != null -> InlineResultGroup(artifacts, ui)
                        reference == null -> DocumentCard(block, ui.services.diagrams, onEditBlock)
                        !editable -> ReferenceCard(reference, ui)
                        else -> InlineChatReference(
                            reference = reference,
                            ui = ui,
                            selected = selection.min < block.range.max && selection.max > block.range.min,
                            onRemove = {
                                val current = ui.state.draft
                                if (current.text == document.source && current.quotes == quotes) {
                                    ui.state.editDraft(current.replace(block.range, ""))
                                    ui.focusInput()
                                }
                            },
                            gapAfter = if (document.source.anotherQuoteAfter(block.range.min)) spacing.extraSmall else 0.dp,
                            start = start.toDp(), end = end.toDp(), height = checkNotNull(metrics).second.toDp(),
                            quote = block.range.min,
                            caret = active?.end?.takeIf { active.collapsed && it in block.range.min..block.range.max },
                        )
                    }
                }
            }.single().measure(if (editable) Constraints.fixedWidth(constraints.maxWidth) else widgetConstraints)
        }
        fun blockInset(index: Int) = if (quoteEditor != null && blocks[index].kind == BlockKind.Reference) 0 else inset
        val heights = blocks.indices.associate { index ->
            blocks[index] to (widgets[index].height + 2 * blockInset(index)).toSp()
        }
        val editor = subcompose("text") {
            val projection = remember(document, ink, active, heights, marker) {
                MarkdownProjection(document, ink, active, heights, marker)
            }
            field(projection) { layout = it }
            val result = layout
            if (onCursor != null && result != null && result.layoutInput.text.text == projection.rendered.text) {
                val view = if (quoteEditor == null) null else remember(document, projection, result, start, end, spacing.extraSmall, metrics) {
                    QuoteLayout(document, projection, result, start, constraints.maxWidth - end,
                        spacing.extraSmall.roundToPx(), metrics?.second ?: 0)
                }
                val caret = quoteEditor?.edgeCaret(document.source, selection.end)
                    ?: view?.cursor(selection.end) ?: result.getCursorRect(projection.originalToTransformed(selection.end))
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
                    val padding = blockInset(index)
                    placeable.place(padding, top + padding, 1f)
                }
            }
        }
    }
}
