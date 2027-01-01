package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalWorkTextStyle

/** One selectable paragraph moves from a two-line preview to the open result.
 * The title and its anchor stay separate from the clipping viewport. */
@Composable
internal fun ReasoningBody(
    event: ToolEvent, source: String, ui: ChatUi?, region: MessageRegion, fold: ChatOption?,
    expanded: Boolean, progress: State<Float>, inset: androidx.compose.ui.unit.Dp,
    entrance: WorkArrival?, interaction: MutableInteractionSource, activity: Boolean,
    content: (@Composable (String) -> Unit)?, toggle: () -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val shape = Aurora.shapes.small
    val p = progress.value
    val preview = Aurora.typography.bodySmall.copy(color = colors.chatMetadata, platformStyle = LocalWorkTextStyle.current)
    val full = Aurora.typography.label.copy(color = colors.chatInk, platformStyle = LocalWorkTextStyle.current)
    val folded = p == 0f
    val transition = thinkingPreview(source, event.status == WorkStatus.Running, folded && !expanded,
        event.status == WorkStatus.Completed)
    val streaming = transition.followTail
    val markdown = event.content.any { it is ToolContent.Markdown }
    val selected = (if (activity) LocalStreamSelection.current else null) ?: rememberSelectionState()
    val selecting = streaming && selected.selectedTexts.isNotEmpty()
    val held = remember(selecting) { transition.text.takeIf { selecting } }
    val text = remember(held, transition.text) { (held ?: transition.text).sanitizedText() }
    val ink = markdownInk()
    val rendered = remember(markdown, streaming, text, ink, ui) {
        when {
            !markdown -> AnnotatedString(text)
            ui == null -> streamMarkup(text, ink, null)
            streaming -> streamMarkup(text, ink) { ui.emit(ChatAction.OpenLink(it)) }
            else -> MarkdownProjection(parseDocument(text), ink).rendered
        }
    }
    val compact = remember(rendered) { rendered.withoutBlankLines() }
    // Rich blocks and a live tail need distinct viewports. A settled
    // paragraph can keep one selectable layout throughout disclosure.
    val shared = markdown && !streaming && content == null && compact === rendered &&
        remember(text) { parseDocument(text).blocks.isEmpty() }
    val style = when {
        shared -> reasoningStyle(preview, full, p)
        folded -> preview
        else -> full
    }
    val displayed = if (folded) compact else rendered
    val measurer = rememberTextMeasurer()
    val gap = spacing.small
    val compactInset = 14.dp + gap
    val position = if (shared) p else if (folded) 0f else 1f
    val left = reasoningInset(compactInset, gap, position)
    val padding = gap * position
    val click = if (expanded) Modifier else Modifier.selectableDisclosure(shape, interaction, selected, toggle)
    val marker = if (expanded) Modifier.testTag("tool-output-${event.id}")
        else Modifier.testTag("tool-preview-${event.id}")
    val density = androidx.compose.ui.platform.LocalDensity.current
    val widthInset = with(density) { compactInset.roundToPx() }
    val top = spacing.extraSmall
    val viewport = if (shared) Modifier.sharedReasoningViewport(p) { region.textLayout }
    else Modifier.reasoningViewport(p, streaming, widthInset, transition.animateSize) { width ->
        region.textLayout?.takeIf { folded && content == null } ?: measurer.measure(
            compact, preview, constraints = Constraints(maxWidth = (width - widthInset).coerceAtLeast(1)),
        )
    }
    CompositionLocalProvider(LocalMessageTarget provides region.target) {
        Box(Modifier.fillMaxWidth().then(marker)
            .then(click)
            .workLine().eventInk(entrance)
            .padding(start = inset, end = gap, top = if (markdown) top else top * p)
            .then(viewport)
            .clip(shape)
            .messageRegion(region, text, selected, fold, format = if (markdown) OutputKind.Markdown else OutputKind.Text)
            .background(colors.chatWorkSurface.copy(alpha = p), shape)
            .border(1.dp, colors.chatDivider.copy(alpha = p), shape)
            .padding(start = left, top = padding, end = padding, bottom = padding)) {
            val body = transition.ink { region.textLayout }.fillMaxWidth().onPlaced { region.textCoordinates = it }
            if (content != null && !folded) {
                content(text)
            } else if (ui != null && markdown && !streaming && (!folded || compact === rendered)) {
                val draft = remember(text) { ChatDraft(text) }
                ReadDocument(draft, ui, body, { region.textLayout = it }, selected, style)
            } else SelectionContainer(state = selected) {
                BasicText(displayed, body.revealResponseWords(displayed.text, streaming) { region.textLayout },
                    style = style, onTextLayout = { region.textLayout = it })
            }
        }
    }
}

/** Keep spans and links on the retained lines. The expanded document keeps the original paragraphs. */
private fun AnnotatedString.withoutBlankLines(): AnnotatedString {
    if ('\n' !in text || text.lineSequence().none { it.isBlank() }) return this
    return androidx.compose.ui.text.buildAnnotatedString {
        var start = 0
        for (line in this@withoutBlankLines.text.lineSequence()) {
            if (line.isNotBlank()) {
                if (length > 0) append('\n')
                append(this@withoutBlankLines.subSequence(start, start + line.length))
            }
            start += line.length
            if (this@withoutBlankLines.text.getOrNull(start) == '\r') start++
            if (this@withoutBlankLines.text.getOrNull(start) == '\n') start++
        }
    }
}
