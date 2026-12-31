package ru.aequicor.uikit.chat

/**
 * Compact UTF-16 offsets, no List<String> or precomposed paragraphs. Retain CRLF on
 * copy, but omit a separating newline at a visual boundary. Never split a surrogate pair.
 */
internal class ToolSlices(
    private val source: CharSequence, markdown: Boolean, previous: ToolSlices? = null,
) {
    private var starts = IntArray(8)
    private val fences = if (markdown) mutableMapOf<Int, String>() else null
    var size = 1
        private set

    init {
        // A known append can only change the last slice. Do not retain old revisions.
        if (previous != null && !markdown) {
            size = previous.size
            starts = previous.starts.copyOf(size.coerceAtLeast(8))
        }
        var cursor = starts[size - 1]
        var lines = 0
        var lineStart = cursor
        var fence: String? = null
        while (cursor < source.length) {
            if (source[cursor++] == '\n') {
                if (markdown) {
                    val line = source.substring(lineStart, cursor - 1).trimStart()
                    if (fence != null && line.trimEnd() == fenceMarker(fence)) {
                        fence = null
                    } else if (fence == null && (line.startsWith("~~~") || line.startsWith("```"))) {
                        fence = line
                    }
                }
                lineStart = cursor
                lines++
            }
            if (cursor == source.length) break
            val length = cursor - starts[size - 1]
            val boundary = lineStart == cursor && (lines >= 24 || length >= 2048 ||
                (markdown && length >= 768 && source[cursor] == '\n' && fence == null))
            if (boundary || (length >= 4096 && !source[cursor].isLowSurrogate() &&
                    source[cursor] != '\n' && source[cursor] != '\r')) {
                if (size == starts.size) starts = starts.copyOf(size * 2)
                if (fence != null) fences?.put(size, fence)
                starts[size++] = cursor
                lines = 0
                lineStart = cursor
            }
        }
    }

    private fun fenceMarker(opening: String) = opening.takeWhile { it == opening.first() }

    fun offset(index: Int): Int = starts[index]

    fun indexAt(offset: Int): Int {
        var low = 0
        var high = size
        while (low + 1 < high) {
            val middle = (low + high) ushr 1
            if (starts[middle] <= offset) low = middle else high = middle
        }
        return low
    }

    fun text(index: Int): String {
        if (size == 1) return source.toString()
        val start = offset(index)
        var end = if (index == size - 1) source.length else offset(index + 1)
        if (end < source.length && source[end - 1] == '\n') {
            end--
            if (end > start && source[end - 1] == '\r') end--
        }
        val part = source.substring(start, end)
        if (fences.isNullOrEmpty()) return part
        return buildString {
            fences[index]?.let { appendLine(it) }
            append(part)
            fences[index + 1]?.let { opening ->
                append('\n').append(opening.takeWhile { it == opening.first() })
            }
        }
    }
}
