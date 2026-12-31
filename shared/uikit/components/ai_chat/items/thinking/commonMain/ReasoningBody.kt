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
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.reasoningViewport
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.theme.Aurora

/** One selectable paragraph moves from a two-line preview to the open result.
 * The title and its anchor stay separate from the clipping viewport. */
@Composable
internal fun ReasoningBody(
    event: ToolEvent, ui: ChatUi, region: MessageRegion, fold: ChatOption?,
    expanded: Boolean, progress: State<Float>, inset: androidx.compose.ui.unit.Dp,
    interaction: MutableInteractionSource, toggle: () -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val shape = Aurora.shapes.small
    val p = progress.value
    val preview = Aurora.typography.bodySmall.copy(color = colors.chatMetadata, platformStyle = null)
    val full = Aurora.typography.label.copy(color = colors.chatInk, platformStyle = null)
    val style = lerp(preview, full, p)
    val selected = rememberSelectionState()
    val text = remember(event.details) { event.details.sanitizedText() }
    val draft = remember(text) { ChatDraft(text) }
    val ink = markdownInk()
    val rendered = remember(event.kind, text, ink) {
        if (event.kind == OutputKind.Markdown) MarkdownProjection(parseDocument(text), ink).rendered
        else AnnotatedString(text)
    }
    val measurer = rememberTextMeasurer()
    val gap = spacing.small
    val compactInset = 14.dp + gap
    val left = androidx.compose.ui.unit.lerp(compactInset, gap, p)
    val click = if (expanded) Modifier else Modifier.selectableDisclosure(shape, interaction, selected, toggle)
    val marker = if (expanded) Modifier.testTag("tool-output-${event.id}")
        else Modifier.testTag("tool-preview-${event.id}")
    val density = androidx.compose.ui.platform.LocalDensity.current
    val widthInset = with(density) { compactInset.roundToPx() }
    val padding = with(density) { gap.roundToPx() }
    // The Markdown paragraph has its own gap even in the compact preview.
    val markdown = event.kind == OutputKind.Markdown
    val top = spacing.extraSmall
    val topInset = with(density) { top.roundToPx() }
    val vertical = topInset + 2 * padding
    val viewport = Modifier.reasoningViewport(p, previewHeight = { width ->
        val first = measurer.measure(rendered, preview, maxLines = 2,
            constraints = Constraints(maxWidth = (width - widthInset).coerceAtLeast(1)))
        first.size.height + if (markdown) topInset else 0
    }, fullHeight = { width ->
        // DocumentLayout has measured its code, diagram and table cards by now.
        // Reuse that projection, including the real paragraph heights, for the
        // expanded endpoint. Measuring the raw source would jump on the last frame.
        val projected = region.textLayout?.layoutInput?.text ?: rendered
        val last = measurer.measure(projected, full,
            constraints = Constraints(maxWidth = (width - 2 * padding).coerceAtLeast(1)))
        last.size.height + vertical
    })
    CompositionLocalProvider(LocalMessageTarget provides region.target) {
        Box(Modifier.fillMaxWidth().then(marker)
            .workLine()
            .padding(start = inset, end = gap)
            .then(viewport)
            .padding(top = if (markdown) top else top * p)
            .clip(shape)
            .then(click)
            .messageRegion(region, text, selected, fold, format = event.kind)
            .background(colors.chatWorkSurface.copy(alpha = p), shape)
            .border(1.dp, colors.chatDivider.copy(alpha = p), shape)
            .padding(start = left, top = gap * p, end = gap * p, bottom = gap * p)) {
            val content = Modifier.fillMaxWidth().onPlaced { region.textCoordinates = it }
            if (event.kind == OutputKind.Markdown) {
                ReadDocument(draft, ui, content, { region.textLayout = it }, selected, style)
            } else SelectionContainer(state = selected) {
                BasicText(rendered, content, style = style, onTextLayout = { region.textLayout = it })
            }
        }
    }
}
