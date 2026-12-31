package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.Dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraStreamingText
import ru.aequicor.uikit.components.ai_chat.StreamingTextPresentation
import ru.aequicor.uikit.motion.streamBoundary

// Bound shaping and Markdown work even when the whole document is one paragraph.
internal const val PreviewWindow = 2048

/** Read at most two nonblank lines from the relevant end, without joining all blocks. */
internal fun thinkingPreviewSource(blocks: List<ToolContent>, tail: Boolean): String {
    val lines = ArrayList<String>(2)
    val order = if (tail) blocks.indices.reversed() else blocks.indices
    val step = if (tail) -1 else 1
    scan@ for (index in order) {
        val block = blocks[index]
        if (block !is ToolContent.Text && block !is ToolContent.Markdown) continue
        val text = block.body
        var cursor = if (tail) text.lastIndex else 0
        while (cursor in text.indices) {
            while (cursor in text.indices && text[cursor].isWhitespace()) cursor += step
            if (cursor !in text.indices) break
            val start = cursor
            var count = 0
            while (cursor in text.indices && count < PreviewWindow && text[cursor] != '\n' && text[cursor] != '\r') {
                cursor += step
                count++
            }
            val left = if (tail) text.streamBoundary(cursor + 1) else start
            val right = if (tail) start + 1 else text.streamBoundary(cursor)
            if (left < right) lines.add(text.substring(left, right))
            if (count == PreviewWindow || lines.size == 2) break@scan
        }
    }
    if (tail) lines.reverse()
    return lines.joinToString("\n")
}

/** The list owns the heading and expanded fragments. Use the same streaming source and
 * two-line viewport as the standalone Activity, without nesting another disclosure. */
@Composable
internal fun LazyThinkingPreview(event: ToolEvent, onOpen: () -> Unit, inset: Dp, stepId: String) {
    val streaming = event.status == WorkStatus.Running
    val markdown = event.content.any { it is ToolContent.Markdown }
    val edge = thinkingPreviewSource(event.content, streaming)
    val region = rememberMessageRegion(MessageTarget(MessagePart.Output, stepId, event.id))
    val interaction = remember { MutableInteractionSource() }
    AuroraStreamingText(
        text = edge,
        streaming = streaming,
        presentation = StreamingTextPresentation.Response,
        markdown = markdown,
    ) { source ->
        if (source.isNotBlank()) {
            ReasoningBody(
                event, source, ui = null, region = region, fold = null,
                expanded = false, progress = rememberUpdatedState(0f),
                inset = inset, entrance = null, interaction = interaction,
                activity = false, content = null, toggle = onOpen,
            )
        }
    }
}
