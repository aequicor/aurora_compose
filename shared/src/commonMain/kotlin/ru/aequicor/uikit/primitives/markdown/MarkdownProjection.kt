@file:Suppress("DEPRECATION")

package ru.aequicor.uikit.primitives.markdown

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraColors

internal data class MarkdownInk(
    val colors: AuroraColors,
    val code: TextStyle,
    val heading: TextStyle,
) {
    fun style(format: Format) = when (format) {
        Format.Strong -> SpanStyle(fontWeight = FontWeight.SemiBold)
        Format.Italic -> SpanStyle(fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.Style)
        Format.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
        Format.Strike -> SpanStyle(textDecoration = TextDecoration.LineThrough)
        Format.Heading -> heading.toSpanStyle().copy(fontWeight = FontWeight.SemiBold)
        Format.Code -> SpanStyle(
            fontFamily = code.fontFamily ?: FontFamily.Monospace,
            fontSize = code.fontSize,
            background = colors.primaryContainer.copy(alpha = .52f),
            color = colors.onPrimaryContainer,
        )
        Format.Link -> SpanStyle(color = colors.info, textDecoration = TextDecoration.Underline)
        Format.Bullet, Format.Task, Format.Quote -> SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun markdownInk() = MarkdownInk(Aurora.colors, Aurora.typography.code, Aurora.typography.titleMedium)

// SelectionContainer returns clipped AnnotatedStrings. Preserve the exact delimiters (including
// link targets) so a partial selection can be pasted back into the same live Markdown editor.
private const val OpenMark = "chat.md.open"
private const val CloseMark = "chat.md.close"
private const val SourceMark = "chat.md.source"

internal fun AnnotatedString.selectedMarkdown(): String {
    val starts = getStringAnnotations(OpenMark, 0, length).groupBy { it.start }
    val ends = getStringAnnotations(CloseMark, 0, length).groupBy { it.end }
    val replacements = getStringAnnotations(SourceMark, 0, length).associateBy { it.start }
    if (starts.isEmpty() && ends.isEmpty() && replacements.isEmpty()) return text
    val value = text
    return buildString {
        for (index in value.indices) {
            starts[index]?.forEach { append(it.item) }
            val source = replacements[index]
            if (source != null) append(source.item) else append(value[index])
            ends[index + 1]?.asReversed()?.forEach { append(it.item) }
        }
    }
}

private data class Replacement(val from: Int, val until: Int, val value: String)

/**
 * Projection is a view, never the document. Both maps contain every UTF-16 boundary, including
 * hidden Markdown delimiters and collapsed multi-line blocks. Selection stays in source space.
 */
internal class MarkdownProjection(
    document: MarkdownDocument,
    ink: MarkdownInk,
    active: TextRange? = null,
    embedded: Map<DocumentBlock, TextUnit> = emptyMap(),
    // Editors can reserve the width of a card for native drag selection and hit testing.
    referenceMarker: String? = null,
) : VisualTransformation, OffsetMapping {
    private val source = document.source
    private val toDisplay = IntArray(source.length + 1)
    private val toSource = IntArray(source.length + 1 + if (referenceMarker == null) 0 else
        embedded.keys.count { it.kind == BlockKind.Reference } * (referenceMarker.length - 1))
    val rendered: AnnotatedString

    init {
        val replacements = mutableListOf<Replacement>()
        // Selection must not change line breaks as its moving endpoint enters a span.
        val selecting = active != null && !active.collapsed
        for (mark in document.decorations) {
            if (active != null) {
                val editing = !selecting && active.end > mark.range.min && active.end < mark.range.max
                val editingAddress = mark.format == Format.Link &&
                    active.min > mark.content.max && active.max < mark.range.max
                if (editing || editingAddress) continue
            }
            if (mark.range.min != mark.content.min) {
                replacements += Replacement(mark.range.min, mark.content.min, mark.value.takeIf {
                    mark.format == Format.Bullet || mark.format == Format.Task || mark.format == Format.Quote
                }.orEmpty())
            }
            if (mark.content.max != mark.range.max) {
                replacements += Replacement(mark.content.max, mark.range.max, "")
            }
        }
        for (block in embedded.keys) {
            // ParagraphStyle already separates adjacent lines. Keep their source caret stops
            // as zero-width anchors rather than making an extra empty row on either side.
            val left = block.range.min
            val right = block.range.max
            val quote = referenceMarker != null && block.kind == BlockKind.Reference
            val before = if (quote) source.breakBefore(left) else if (source.getOrNull(left - 1) == '\n') 1 else 0
            val after = if (quote) source.breakAt(right) else if (source.getOrNull(right) == '\n') 1 else 0
            if (before > 0) replacements += Replacement(left - before, left, "\u200B")
            replacements += Replacement(left, right, if (quote) requireNotNull(referenceMarker) else "\u2003")
            if (after > 0) replacements += Replacement(right, right + after, "\u200B")
        }
        val output = StringBuilder()
        var offset = 0
        fun copyTo(end: Int) {
            while (offset < end) {
                toDisplay[offset] = output.length
                toSource[output.length] = offset
                output.append(source[offset++])
            }
            toDisplay[offset] = output.length
            toSource[output.length] = offset
        }
        for ((from, until, value) in replacements.sortedWith(compareBy({ it.from }, { -it.until }))) {
            if (from < offset) continue
            copyTo(from)
            while (offset < until) toDisplay[offset++] = output.length
            // Every position in an expanded placeholder belongs to its nearer source edge.
            for (i in 1 until value.length) toSource[output.length + i] = if (i <= value.length / 2) from else until
            output.append(value)
            toDisplay[until] = output.length
            toSource[output.length] = until
        }
        copyTo(source.length)
        rendered = buildAnnotatedString {
            append(output.toString())
            for (mark in document.decorations) {
                val left = toDisplay[mark.range.min]
                val right = toDisplay[mark.range.max]
                if (left >= right) continue
                val style = ink.style(mark.format)
                if (selecting && active != null && mark.format == Format.Code) {
                    // Remove only the selected part of the inline code background.
                    val start = toDisplay[active.min].coerceIn(left, right)
                    val end = toDisplay[active.max].coerceIn(left, right)
                    if (left < start) addStyle(style, left, start)
                    if (start < end) addStyle(style.copy(background = Color.Unspecified), start, end)
                    if (end < right) addStyle(style, end, right)
                } else addStyle(style, left, right)
                if (active != null) continue
                val prefix = source.substring(mark.range.min, mark.content.min)
                val suffix = source.substring(mark.content.max, mark.range.max)
                when (mark.format) {
                    Format.Bullet, Format.Task, Format.Quote ->
                        addStringAnnotation(SourceMark, prefix, left, left + 1)
                    else -> {
                        if (prefix.isNotEmpty()) addStringAnnotation(OpenMark, prefix, left, right)
                        if (suffix.isNotEmpty()) addStringAnnotation(CloseMark, suffix, left, right)
                    }
                }
            }
            if (active == null) {
                for (change in replacements) {
                    if (change.value == "\u200B" && source.getOrNull(change.from) == '\n') {
                        val at = toDisplay[change.from]
                        addStringAnnotation(SourceMark, "\n", at, at + 1)
                    }
                }
            }
            val starts = if (referenceMarker == null) emptySet() else embedded.keys.mapTo(mutableSetOf()) { it.range.min }
            for (block in document.blocks) {
                val left = toDisplay[block.range.min]
                val right = toDisplay[block.range.max]
                if (right <= left) continue
                val height = embedded[block]
                if (height != null) {
                    if (active == null) {
                        val raw = if (block.kind == BlockKind.Reference) quoteMarkdown(block.content)
                            else source.substring(block.range.min, block.range.max)
                        addStringAnnotation(SourceMark, raw, left, right)
                    }
                    // Between consecutive objects the separator belongs to the preceding
                    // paragraph. Leaving an unstyled zero-width character creates a phantom line.
                    val next = block.range.max + source.breakAt(block.range.max)
                    val end = if (next in starts) toDisplay[next] else right
                    addStyle(ParagraphStyle(lineHeight = height, lineHeightStyle = LineHeightStyle(
                        LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None,
                    )), left, end)
                } else if (block.kind != BlockKind.Reference) {
                    addStyle(ink.code.toSpanStyle().copy(background = ink.colors.surfaceInset), left, right)
                }
            }
        }
    }

    override fun originalToTransformed(offset: Int) = toDisplay[offset.coerceIn(0, source.length)]
    override fun transformedToOriginal(offset: Int) = toSource[offset.coerceIn(0, rendered.length)]
    override fun filter(text: AnnotatedString): TransformedText =
        if (text.text == source) TransformedText(rendered, this) else TransformedText(text, OffsetMapping.Identity)
}

internal fun String.breakAt(offset: Int): Int = when (getOrNull(offset)) {
    '\r' -> if (getOrNull(offset + 1) == '\n') 2 else 1
    '\n' -> 1
    else -> 0
}

internal fun String.breakBefore(offset: Int): Int = when (getOrNull(offset - 1)) {
    '\n' -> if (getOrNull(offset - 2) == '\r') 2 else 1
    '\r' -> 1
    else -> 0
}
