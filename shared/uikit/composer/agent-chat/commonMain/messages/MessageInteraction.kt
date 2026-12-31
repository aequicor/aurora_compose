package ru.aequicor.uikit.chat

import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.round
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S
import ru.aequicor.uikit.primitives.markdown.selectedMarkdown
import ru.aequicor.uikit.theme.Aurora

internal data class SelectedPart(val reference: MessageReference, val plain: String)

/** The selection belongs to one presentation. Offscreen rows need not stay composed. */
@Stable
internal class TranscriptSelection {
    val kept = mutableStateListOf<SelectedPart>()
    private var active: SelectionState? = null

    fun track(selection: SelectionState?) { active = selection }

    fun include(part: SelectedPart) {
        if (part !in kept) kept.add(part)
    }

    fun toggle(part: SelectedPart) {
        if (!kept.remove(part)) kept.add(part)
    }

    fun selected(current: SelectedPart?) = (kept + listOfNotNull(current)).distinct()

    fun forget(selection: SelectionState?) {
        if (active === selection) active = null
    }

    fun clear() {
        active?.clear()
        active = null
        kept.clear()
    }
}

internal data class MessageContext(
    val source: MessageReference,
    val selected: List<SelectedPart>,
    val fold: ChatOption? = null,
    val files: List<ChatOption> = emptyList(),
)

internal class MessageRegion(val target: MessageTarget) {
    var coordinates: LayoutCoordinates? = null
    var selection: SelectionState? = null
    var raw = ""
    var format = OutputKind.Markdown
    var fold: ChatOption? = null
    var fileActions: List<ChatOption> = emptyList()
    var textLayout: TextLayoutResult? = null
    var textCoordinates: LayoutCoordinates? = null
    var pressedAt: Int? = null
    val objectSelectable get() = target.part == MessagePart.Tool || target.part == MessagePart.Attachment

    fun contains(point: Offset) = coordinates?.takeIf { it.isAttached }?.boundsInWindow()?.contains(point) == true

    fun begin(point: Offset) {
        val origin = (textCoordinates ?: coordinates)?.takeIf { it.isAttached }?.positionInWindow() ?: return
        pressedAt = textLayout?.getOffsetForPosition(point - origin)
    }

    fun selected(message: MessageReference): SelectedPart? {
        val fragments = selection?.selectedTexts?.filter { it.isNotEmpty() } ?: return null
        val plain = fragments.joinToString("\n") { it.text }
        if (plain.isBlank()) return null
        val markdown = fragments.joinToString("\n") { it.selectedMarkdown() }
        val display = textLayout?.layoutInput?.text?.text ?: raw
        // Pick the actual occurrence when a word repeats. A reverse drag starts at its right edge.
        val start = pressedAt
        val found = if (start == null) display.indexOf(plain) else {
            val matches = generateSequence(display.indexOf(plain)) { value ->
                if (value < 0) null else display.indexOf(plain, value + 1)
            }.takeWhile { it >= 0 }
            matches.minByOrNull { minOf(kotlin.math.abs(it - start), kotlin.math.abs(it + plain.length - start)) } ?: -1
        }
        val range = if (found >= 0) TextRange(found, found + plain.length) else null
        return SelectedPart(message.copy(text = markdown, target = target.copy(range = range), format = format), plain)
    }
}

internal val LocalMessageInteraction = staticCompositionLocalOf<MessageInteraction?> { null }
internal val LocalMessageTarget = staticCompositionLocalOf { MessageTarget() }

/** One menu per row. Resolve the deepest *visible* part at the original pointer position
 * before selection ownership passes to the popup. A file gets precedence over its row. */
internal class MessageInteraction(val ui: ChatUi, val menu: ChatMenuState, val id: String) {
    enum class HeadingPlacement { Overlay, LimitedLift, InFlow }
    val regions = linkedSetOf<MessageRegion>()
    var origin: LayoutCoordinates? = null
    // Distances from the edges of the reading rail. Only a following
    // disclosure reads these values, and only for visible rows.
    var trailingInk by mutableIntStateOf(0)
    var closedWidth by mutableIntStateOf(0)
    var railWidth by mutableIntStateOf(0)
    var source: MessageReference = MessageReference(null, "")
    val selection get() = ui.selection
    val selecting get() = regions.any { it.selection?.selectedTexts?.isNotEmpty() == true }

    fun headingPlacement(older: ChatMessage?, gap: Int): HeadingPlacement {
        if (older !is UserMessage || ui.child != null) return HeadingPlacement.InFlow
        val prior = ui.navigation.rows[older.id] ?: return HeadingPlacement.InFlow
        if (prior.trailingInk + closedWidth + gap > railWidth) return HeadingPlacement.InFlow
        if (ui.state.snapshot.messages.firstOrNull()?.id != older.id) return HeadingPlacement.Overlay
        // The title can fit above the answer even when the top toolbar prevents
        // lifting the first question by the entire height of that title.
        val toolbar = ui.barBounds
        val frame = ui.visibleBounds
        if (toolbar.isEmpty || ui.state.snapshot.settings == null || ui.state.snapshot.disconnected != null) {
            return HeadingPlacement.LimitedLift
        }
        val margin = (frame.width - prior.railWidth) / 2
        val width = prior.closedWidth + gap
        val hitsBar = if (toolbar.center.x < frame.center.x) toolbar.right + width > frame.right - margin
            else toolbar.left - width < frame.left + margin
        return if (hitsBar) HeadingPlacement.LimitedLift else HeadingPlacement.Overlay
    }

    fun activeSelection(): SelectedPart? = regions.firstNotNullOfOrNull { it.selected(source) }
    fun context(point: Offset? = null): MessageContext {
        val hits = point?.let { at -> regions.filter { it.contains(at) }.sortedByDescending { it.target.priority } }.orEmpty()
        val region = hits.firstOrNull()
        val selected = selection.selected(region?.selected(source) ?: activeSelection())
        val subject = if (region != null && region.raw.isNotEmpty()) {
            source.copy(text = region.raw, target = region.target, format = region.format)
        } else source
        return MessageContext(subject, selected, hits.firstNotNullOfOrNull { it.fold },
            if (selected.isEmpty()) region?.fileActions.orEmpty() else emptyList())
    }

    fun openContext(point: Offset? = null, touch: Boolean = false) {
        val actions = context(point)
        if (actions.source.text.isBlank() && actions.fold == null && actions.files.isEmpty() &&
            actions.selected.isEmpty() && !touch) return
        menu.show(if (touch) null else point?.round(), context = actions)
    }

    fun modifier(): Modifier = Modifier.onGloballyPositioned { origin = it }.then(pointerArea(null))

    // When collapsed the heading is outside the parent layout. Compose can
    // deliver its press to the child alone. Resolve it in that child's space.
    fun pointerArea(overlay: MessageRegion?): Modifier = Modifier.pointerInput(this, overlay) {
        awaitPointerEventScope {
            var gesture: MessageRegion? = null
            var accumulate = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val input = event.changes.firstOrNull { it.type == PointerType.Mouse || it.type == PointerType.Stylus }
                    ?: continue
                if (event.type == PointerEventType.Press) {
                    if (input.isConsumed) continue
                    val space = if (overlay == null) origin else overlay.coordinates
                    val at = space?.takeIf { it.isAttached }?.localToWindow(input.position) ?: continue
                    val region = overlay ?: regions.filter { it.contains(at) }.maxByOrNull { it.target.priority } ?: continue
                    if (event.buttons.isSecondaryPressed) {
                        input.consume()
                        openContext(at)
                        continue
                    }
                    if (!event.buttons.isPrimaryPressed) continue
                    accumulate = event.keyboardModifiers.isMetaPressed || event.keyboardModifiers.isCtrlPressed
                    if (accumulate) activeSelection()?.let(selection::include)
                    if (accumulate && region.objectSelectable) {
                        selection.toggle(SelectedPart(source.copy(text = region.raw, target = region.target, format = region.format), region.raw))
                        input.consume()
                        gesture = null
                    } else {
                        region.begin(at)
                        gesture = region
                    }
                } else if (event.type == PointerEventType.Release) {
                    val region = gesture ?: continue
                    gesture = null
                    awaitPointerEvent(PointerEventPass.Final)
                    val current = region.selected(source)
                    if (current != null) {
                        selection.track(region.selection)
                        if (accumulate) selection.include(current)
                    }
                }
            }
        }
    }
}

/** Consume both halves of Copy. Foundation can otherwise overwrite the rich
 * clipboard entry with a second plain-text copy on key release. */
internal fun Modifier.messageShortcuts(
    owner: MessageInteraction, copy: MessageCopy,
): Modifier = onPreviewKeyEvent { event ->
    when {
        event.key == Key.C && (event.isCtrlPressed || event.isMetaPressed) -> {
            val parts = owner.selection.selected(owner.activeSelection())
            if (parts.isNotEmpty() && event.type == KeyEventType.KeyDown) copySelection(parts, copy)
            parts.isNotEmpty()
        }
        event.type != KeyEventType.KeyDown -> false
        event.key == Key.F10 && event.isShiftPressed -> {
            owner.openContext()
            true
        }
        event.key == Key.Escape && (owner.selecting || owner.selection.kept.isNotEmpty()) -> {
            owner.regions.forEach { it.selection?.clear() }
            owner.selection.clear()
            true
        }
        else -> false
    }
}

private val MessageTarget.priority: Int get() = when (part) {
    MessagePart.Body -> 0
    MessagePart.History -> 1
    MessagePart.Step -> 2
    MessagePart.Tool, MessagePart.Interim -> 3
    MessagePart.Output -> 4
    MessagePart.Code -> 5
    MessagePart.Attachment -> 6
}

@Composable
internal fun rememberMessageRegion(target: MessageTarget): MessageRegion {
    val owner = LocalMessageInteraction.current
    return remember(owner, target) { MessageRegion(target) }
}

@Composable
internal fun Modifier.messageRegion(
    region: MessageRegion,
    text: String,
    selection: SelectionState? = null,
    fold: ChatOption? = null,
    files: List<ChatOption> = emptyList(),
    format: OutputKind = OutputKind.Markdown,
): Modifier {
    val owner = LocalMessageInteraction.current ?: return this
    DisposableEffect(owner, region) {
        owner.regions.add(region)
        onDispose {
            owner.regions.remove(region)
            owner.selection.forget(region.selection)
        }
    }
    SideEffect {
        region.raw = text
        region.format = format
        region.selection = selection
        region.fold = fold
        region.fileActions = files
    }
    val placed = onGloballyPositioned { region.coordinates = it }
    val chosen = owner.selection.kept.filter {
        it.reference.sourceId == owner.id && it.reference.target.copy(range = null) == region.target
    }
    val flash = owner.ui.navigation.marked?.takeIf {
        it.id == owner.id && it.target.copy(range = null) == region.target
    }
    if (flash == null && chosen.isEmpty()) return placed
    val selectionTint = Aurora.colors.primary
    val sourceTint = Aurora.colors.chatSourceHighlight
    val found = if (flash == null) placed else {
        val label = S.ChatSourceHighlighted.text
        placed.semantics { stateDescription = label }
    }
    return found.drawWithContent {
        val box = region.coordinates
        val text = region.textCoordinates
        val origin = if (box?.isAttached == true && text?.isAttached == true) box.localPositionOf(text, Offset.Zero)
            else Offset.Zero
        val layout = region.textLayout
        fun highlight(range: TextRange?, tint: Color, alpha: Float) {
            if (alpha <= 0f) return
            val color = tint.copy(alpha = alpha)
            if (layout != null && range != null && range.min >= 0 && range.max <= layout.layoutInput.text.length) {
                translate(origin.x, origin.y) {
                    drawPath(layout.getPathForRange(range.min, range.max), color)
                }
            } else drawRect(color)
        }
        // The body is already clipped to the bubble. Tint its surface, not
        // the glyphs or the surrounding margins. Nested panels may paint an
        // opaque surface of their own, so apply their lighter cue on top.
        if (flash != null && region.target.part == MessagePart.Body) {
            val opacity = if (flash.target.range == null) .62f else .80f
            highlight(flash.target.range, sourceTint, opacity * flash.glow.alpha)
        }
        drawContent()
        if (flash != null && region.target.part != MessagePart.Body) {
            highlight(flash.target.range, sourceTint, .36f * flash.glow.alpha)
        }
        chosen.forEach { highlight(it.reference.target.range, selectionTint, .16f) }
    }
}
