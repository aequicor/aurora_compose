package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.primitives.markdown.BlockKind
import ru.aequicor.uikit.primitives.markdown.Decoration
import ru.aequicor.uikit.primitives.markdown.DocumentBlock
import ru.aequicor.uikit.primitives.markdown.Format
import ru.aequicor.uikit.primitives.markdown.MarkdownDocument
import ru.aequicor.uikit.primitives.markdown.breakAt

/** Only files selected by the host are eligible. Links are lookup keys, never fetch instructions. */
internal class InlineResults(
    val document: MarkdownDocument,
    val previews: Map<DocumentBlock, List<ChatFile>>,
    val trailing: List<ChatFile>,
)

private fun String.linkPath(): String =
    removePrefix("file://").replace('\\', '/').removePrefix("./").replace("%20", " ", ignoreCase = true)

/**
 * Preserve source offsets for quoting, selection and highlighting. An independent link occupies
 * its whole paragraph. A link in prose keeps its text, with the preview on the paragraph break.
 * The final paragraph needs no synthetic break because its files already follow the text.
 */
internal fun MarkdownDocument.withInlineResults(files: List<ChatFile>): InlineResults {
    val candidates = files.filter { it.displayInline && it.html && !it.htmlSourceUri.isNullOrBlank() }
        .map { it to it.htmlSourceUri.orEmpty().linkPath() }
    if (candidates.isEmpty()) return InlineResults(this, emptyMap(), files)

    val links = decorations.filter { it.format == Format.Link && it.paragraph != null }
    val rendered = mutableSetOf<String>()
    val previews = linkedMapOf<DocumentBlock, List<ChatFile>>()
    val last = mutableListOf<ChatFile>()
    val replaced = mutableListOf<TextRange>()
    for ((paragraph, marks) in links.groupBy { requireNotNull(it.paragraph) }) {
        val matches = marks.mapNotNull { mark ->
            val target = mark.value.linkPath().takeIf { it.isNotBlank() } ?: return@mapNotNull null
            candidates.singleOrNull { (_, path) ->
                path == target || (!target.startsWith('/') && path.endsWith("/$target"))
            }?.first?.takeIf { rendered.add(it.id) }
        }
        if (matches.isEmpty()) continue
        val onlyLink = marks.singleOrNull()?.let { source.isStandalone(paragraph, it) } == true
        val end = paragraph.max
        val lineBreak = source.breakAt(end)
        val range = when {
            onlyLink -> paragraph.also { replaced += it }
            lineBreak > 0 -> TextRange(end, end + lineBreak)
            else -> {
                last += matches
                continue
            }
        }
        val block = DocumentBlock(BlockKind.HtmlResult, range, matches.first().id)
        previews[block] = matches
    }
    val body = if (previews.isEmpty()) this else copy(
        decorations = decorations.filterNot { mark ->
            replaced.any { mark.range.min >= it.min && mark.range.max <= it.max }
        },
        blocks = (blocks + previews.keys).sortedBy { it.range.min },
    )
    return InlineResults(body, previews, last + files.filterNot { it.id in rendered })
}

private fun String.isStandalone(paragraph: TextRange, link: Decoration): Boolean =
    substring(paragraph.min, link.range.min).isBlank() && substring(link.range.max, paragraph.max).isBlank()

@Composable
internal fun InlineResultGroup(files: List<ChatFile>, ui: ChatUi) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ResultFiles(files, ui)
    }
}

@Composable
internal fun ResultFiles(files: List<ChatFile>, ui: ChatUi) {
    val renderer = ui.services.htmlPreview
    for (file in files) key(file.ownerMessageId, file.id) {
        if (file.displayInline && file.html && renderer != null) {
            renderer(file, Modifier.fillMaxWidth())
        } else FileTile(file, ui, draft = false, result = true)
    }
}
