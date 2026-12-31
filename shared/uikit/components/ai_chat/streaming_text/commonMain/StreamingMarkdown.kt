package ru.aequicor.uikit.components.ai_chat

import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import ru.aequicor.uikit.primitives.markdown.*

/** Supply only temporary closing markers for the current partial line. Never change the
 * original value, interpret unfinished destinations as links, or edit a fenced code block. */
internal fun streamingMarkdownPreview(source: String): String {
    if (source.isEmpty()) return source
    val lineStart = source.lastIndexOf('\n') + 1
    val line = source.substring(lineStart)
    if (line.none { it in "*_~`[](" }) return source
    if (source.contains("```") || source.contains("~~~")) {
        var fence: String? = null
        for (part in source.lineSequence()) {
            val trimmed = part.trimStart()
            val marker = trimmed.firstOrNull() ?: continue
            if (marker != '`' && marker != '~') continue
            val prefix = trimmed.takeWhile { it == marker }
            if (prefix.length < 3) continue
            val open = fence
            if (open == null) fence = prefix
            else if (prefix.startsWith(open) && trimmed.substring(prefix.length).isBlank()) fence = null
        }
        if (fence != null) return source
    }
    var preview = line
    val stack = mutableListOf<String>()
    var startLink = -1
    var i = 0
    while (i < preview.length) {
        val char = preview[i]
        val before = preview.getOrNull(i - 1)
        val open = stack.lastOrNull()
        if (open?.first() == '`' && char != '`') { i++; continue }
        if (char == '\\') { i += 2; continue }
        if (char == '[') startLink = i
        if (char == ']' && startLink >= 0) {
            if (preview.getOrNull(i+1) == '(') {
                val end = preview.destinationEnd(i + 2)
                if (end < 0) {
                    preview = preview.take(i).removeRange(startLink, startLink+1)
                    startLink = -1
                    break
                }
                i = end
            }
            startLink = -1
        }
        if (char !in "*_~`") { i++; continue }
        val start = i
        while (preview.getOrNull(i) == char) i++
        val mark = preview.substring(start, i)
        val next = preview.getOrNull(i)
        if (open?.first() == '`' && mark != open && next != null) continue
        if (mark == open && (char == '`' || before?.isWhitespace() == false)) {
            stack.removeAt(stack.lastIndex)
        } else if (next == null && open?.startsWith(mark) == true) {
            preview = preview.take(start)
        } else if (char == '`' || ((before == null || before.isWhitespace() || before in "([{") &&
            (next == null || !next.isWhitespace()) && (char != '~' || mark.length == 2))) {
            if (next == null) preview = preview.take(start) else stack += mark
        }
    }
    if (startLink in preview.indices) preview = preview.removeRange(startLink, startLink+1)
    if (preview == line && stack.isEmpty()) return source
    return source.take(lineStart) + preview + stack.asReversed().joinToString("")
}

// The first ')' may belong to a balanced pair inside the address. Only an
// unescaped outer delimiter can finish a link. Angle destinations allow literal ')'.
private fun String.destinationEnd(start: Int): Int {
    var nested = 0
    var angle = getOrNull(start) == '<'
    var i = start
    while (i < length) {
        when {
            this[i] == '\\' -> i++
            angle -> if (this[i] == '>') angle = false
            this[i] == '(' -> nested++
            this[i] == ')' -> if (nested == 0) return i else nested--
        }
        i++
    }
    return -1
}

internal fun streamMarkup(
    text: String,
    ink: MarkdownInk,
    onLink: ((String) -> Unit)?,
): AnnotatedString {
    val doc = parseMarkdown(text)
    val view = MarkdownProjection(doc, ink)
    val body = view.withLinks(doc, onLink)
    if (doc.blocks.isEmpty()) return body
    return buildAnnotatedString {
        var at = 0
        for (block in doc.blocks) {
            val left = view.originalToTransformed(block.range.min)
            val right = view.originalToTransformed(block.range.max)
            if (left < at) continue
            append(body.subSequence(at, left))
            when (block.kind) {
                BlockKind.Table -> tableRows(block.content).forEachIndexed { row, cells ->
                    if (row > 0) append('\n')
                    withStyle(SpanStyle(fontWeight = if (row == 0) FontWeight.SemiBold else FontWeight.Normal)) {
                        cells.forEachIndexed { column, cell ->
                            if (column > 0) append("  │  ")
                            val inline = parseMarkdown(cell)
                            append(MarkdownProjection(inline, ink).withLinks(inline, onLink))
                        }
                    }
                }
                BlockKind.Code, BlockKind.Diagram -> {
                    val patch = block.language == "diff" || block.language == "patch"
                    block.content.lines().forEachIndexed { index, line ->
                        if (index > 0) append('\n')
                        val colors = ink.colors
                        val style = when {
                            patch && line.startsWith('+') -> SpanStyle(colors.diffAdded, background = colors.diffAddedSurface)
                            patch && line.startsWith('-') -> SpanStyle(colors.diffRemoved, background = colors.diffRemovedSurface)
                            else -> SpanStyle(colors.textSecondary, background = colors.surfaceInset)
                        }
                        withStyle(ink.code.toSpanStyle().merge(style)) { append(line) }
                    }
                }
                BlockKind.Reference -> append(block.content)
                BlockKind.HtmlResult -> append(body.subSequence(left, right))
            }
            at = right
        }
        append(body.subSequence(at, body.length))
    }
}

private fun MarkdownProjection.withLinks(doc: MarkdownDocument, onLink: ((String) -> Unit)?): AnnotatedString {
    if (onLink == null || doc.decorations.none { it.format == Format.Link }) return rendered
    return buildAnnotatedString {
        append(rendered)
        for (link in doc.decorations) {
            if (link.format != Format.Link) continue
            val start = originalToTransformed(link.content.min)
            val end = originalToTransformed(link.content.max)
            if (end > start) addLink(LinkAnnotation.Clickable(link.value) { onLink(link.value) }, start, end)
        }
    }
}

internal fun AnnotatedString.streamRows(): List<AnnotatedString> = buildList {
    var first = 0
    for (i in 0..length) {
        if (i == length || text[i] == '\n') {
            val end = if (i > first && text[i-1] == '\r') i-1 else i
            if (end > first) add(subSequence(first, end))
            first = i+1
        }
    }
}
