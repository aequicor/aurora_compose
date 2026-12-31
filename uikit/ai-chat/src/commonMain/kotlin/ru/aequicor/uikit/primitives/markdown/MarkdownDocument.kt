package ru.aequicor.uikit.primitives.markdown

import androidx.compose.ui.text.TextRange
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser
import org.intellij.markdown.MarkdownElementTypes as E
import org.intellij.markdown.MarkdownTokenTypes as T
import org.intellij.markdown.flavours.gfm.GFMElementTypes as G
import org.intellij.markdown.flavours.gfm.GFMTokenTypes as GT

internal enum class Format { Strong, Italic, Strike, Underline, Code, Link, Heading, Bullet, Task, Quote }
internal data class Decoration(
    val format: Format,
    val range: TextRange,
    val content: TextRange,
    val value: String = "",
    /** Top-level Markdown paragraph of an inline link, used only by read-only renderers. */
    val paragraph: TextRange? = null,
)

internal enum class BlockKind { Code, Table, Diagram, Reference, HtmlResult }
internal data class DocumentBlock(
    val kind: BlockKind,
    val range: TextRange,
    val content: String,
    val language: String = "",
    val referenceIndex: Int? = null,
    val closed: Boolean = true,
)

internal data class MarkdownDocument(
    val source: String,
    val decorations: List<Decoration>,
    val blocks: List<DocumentBlock>,
) {
    fun blockAt(offset: Int) = blocks.firstOrNull { offset in it.range.min..it.range.max }
    fun linkAt(offset: Int) = decorations.firstOrNull {
        it.format == Format.Link && offset in it.content.min..it.content.max
    }?.value
}

private val headingTypes = setOf(E.ATX_1, E.ATX_2, E.ATX_3, E.ATX_4, E.ATX_5, E.ATX_6)
private val headingStart = Regex("^#{1,6}[ \\t]+")
private val fenceStart = Regex("^\\s*(`{3,}|~{3,})\\s*([^\\s]*)")
private val delimiter = Regex("^\\s*:?-{2,}:?\\s*$")

// A literal, attribute-free underline is the only inline HTML extension.
// It is a text decoration. No HTML parser or external resource is involved.
private val underline = Regex("""<u>([^\r\n]+?)</u>""")

internal fun parseMarkdown(source: String, quotes: List<String> = emptyList()): MarkdownDocument {
    val styles = mutableListOf<Decoration>()
    val blocks = mutableListOf<DocumentBlock>()
    val gfm = GFMFlavourDescriptor()
    var segment = 0
    fun visit(node: ASTNode, depth: Int, paragraph: TextRange? = null) {
        if (depth > 96) return
        val start = segment + node.startOffset
        val end = segment + node.endOffset
        if (start >= end || end > source.length) return
        val range = TextRange(start, end)
        fun span(format: Format, left: Int, right: Int = left, value: String = "") {
            if (left + right <= end - start) {
                styles += Decoration(
                    format, range, TextRange(start + left, end - right), value,
                    paragraph = if (format == Format.Link) paragraph else null,
                )
            }
        }
        when (node.type) {
            E.STRONG -> span(Format.Strong, 2)
            E.EMPH -> span(Format.Italic, 1)
            G.STRIKETHROUGH -> span(Format.Strike, 2)
            E.CODE_SPAN -> {
                val ticks = source.substring(start, end).takeWhile { it == '`' }.length
                span(Format.Code, ticks)
                return
            }
            E.INLINE_LINK -> {
                val label = node.children.find { it.type == E.LINK_TEXT }
                val target = node.children.find { it.type == E.LINK_DESTINATION }
                if (label != null && target != null) {
                    val link = source.substring(segment + target.startOffset, segment + target.endOffset)
                        .removeSurrounding("<", ">")
                    span(Format.Link, label.startOffset - node.startOffset + 1, node.endOffset - label.endOffset + 1, link)
                    label.children.forEach { visit(it, depth + 1) }
                }
                return
            }
            E.AUTOLINK, GT.GFM_AUTOLINK -> {
                val url = source.substring(start, end)
                span(Format.Link, if (url.startsWith('<')) 1 else 0, value = url.removeSurrounding("<", ">"))
                return
            }
            in headingTypes -> span(Format.Heading, headingStart.find(source.substring(start, end))?.value?.length ?: 0, 0)
            T.LIST_BULLET -> span(Format.Bullet, 1, 0, "•")
            GT.CHECK_BOX -> span(Format.Task, 3, 0, if (source.getOrNull(start + 1)?.lowercaseChar() == 'x') "☑" else "☐")
            T.BLOCK_QUOTE -> span(Format.Quote, 1, 0, "│")
            E.CODE_FENCE -> {
                val raw = source.substring(start, end)
                val open = fenceStart.find(raw) ?: return
                val language = open.groupValues[2].lowercase()
                val fence = open.groupValues[1]
                val body = raw.substringAfter('\n', "")
                val closed = body.substringAfterLast('\n').trim().let { line ->
                    line.length >= fence.length && line.all { it == fence.first() }
                }
                val code = if (closed) body.substringBeforeLast('\n', "").removeSuffix("\r") else body
                val kind = if (language == "mermaid" || language == "plantuml") BlockKind.Diagram else BlockKind.Code
                blocks += DocumentBlock(kind, range, code, language, closed = closed)
                return
            }
            G.TABLE -> {
                blocks += DocumentBlock(BlockKind.Table, range, source.substring(start, end))
                return
            }
        }
        val parent = if (depth == 1 && node.type == E.PARAGRAPH) {
            // A CR retained as layout padding by the parser still belongs to the paragraph break.
            if (source.getOrNull(end - 1) == '\r' && source.getOrNull(end) == '\n') TextRange(start, end - 1)
            else range
        } else paragraph
        node.children.forEach { visit(it, depth + 1, parent) }
    }

    // Parse around quote objects so an unfinished fence or emphasis cannot swallow a card.
    fun parseSegment(end: Int) {
        if (end <= segment) return
        val text = source.substring(segment, end)
        if (text.none { it in "*_~`#[|<>-+" }) return
        val root = try {
            // Keep original UTF-16 offsets. The parser treats a bare CR on an otherwise
            // empty line as paragraph text, so use whitespace of the same length in its input.
            val input = if ('\r' in text) text.replace("\r\n", " \n") else text
            MarkdownParser(gfm, false, CancellationToken.NonCancellable).buildMarkdownTreeFromString(input as CharSequence)
        } catch (_: IllegalArgumentException) {
            return // A partially typed document is still editable as plain text.
        }
        visit(root, 0)
        if ("<u>" in text) for (match in underline.findAll(text)) {
            val from = segment + match.range.first
            val until = segment + match.range.last + 1
            if (blocks.any { it.range.min < until && it.range.max > from } ||
                styles.any { it.format == Format.Code && it.range.min < until && it.range.max > from }) continue
            styles += Decoration(Format.Underline, TextRange(from, until), TextRange(from + 3, until - 4))
        }
    }

    var index = 0
    if (quotes.isNotEmpty()) source.forEachIndexed { i, char ->
        if (char == '\uFFFC' && index < quotes.size) {
            parseSegment(i)
            blocks += DocumentBlock(BlockKind.Reference, TextRange(i, i + 1), quotes[index], referenceIndex = index)
            index++
            segment = i + 1
        }
    }
    parseSegment(source.length)
    return MarkdownDocument(source, styles, blocks)
}

internal fun tableRows(markdown: String): List<List<String>> = markdown.lines().mapNotNull { line ->
    val body = line.trim().removePrefix("|").removeSuffix("|")
    val cells = mutableListOf<String>()
    val cell = StringBuilder()
    var escaped = false
    var code = false
    for (c in body) {
        when {
            escaped -> { if (c != '|') cell.append('\\'); cell.append(c); escaped = false }
            c == '\\' -> escaped = true
            c == '`' -> { code = !code; cell.append(c) }
            c == '|' && !code -> { cells.add(cell.toString().trim()); cell.clear() }
            else -> cell.append(c)
        }
    }
    if (escaped) cell.append('\\')
    cells += cell.toString().trim()
    cells.takeUnless { it.all(delimiter::matches) }
}

internal fun quoteMarkdown(text: String): String = text.lines().joinToString("\n") { "> $it" }
