package ru.aequicor.uikit.chat

/** The same parser drives the counts and both line-number columns. Keep one
 * checkpoint per lazy slice, including the current hunk's remaining lines. */
internal class ToolDiff(private val patch: ToolContent.Diff) {
    private val checkpoints = mutableMapOf<Int, Cursor>()
    var added = 0
        private set
    var removed = 0
        private set
    var file: String? = null
        private set

    val green: Int get() = when {
        added == 0 -> 0
        removed == 0 -> 5
        else -> ((5.0 * added / (added + removed)) + 0.5).toInt().coerceIn(1, 4)
    }

    private data class Cursor(
        var old: Int? = null, var new: Int? = null,
        var leftOld: Int = 0, var leftNew: Int = 0,
    ) {
        val inHunk get() = leftOld > 0 || leftNew > 0

        fun advance(line: String): Char {
            if (line.startsWith("@@")) {
                val hunk = range.find(line)
                old = hunk?.groupValues?.get(1)?.toIntOrNull()
                new = hunk?.groupValues?.get(3)?.toIntOrNull()
                leftOld = hunk?.groupValues?.get(2)?.toIntOrNull() ?: 1
                leftNew = hunk?.groupValues?.get(4)?.toIntOrNull() ?: 1
                return '@'
            }
            if (!inHunk && (line.fileMarker("+++") || line.fileMarker("---") ||
                    line.startsWith("diff --git ") || line.startsWith("index "))) {
                old = null
                new = null
                return '#'
            }
            val sign = line.firstOrNull() ?: return '#'
            if (sign != '+' && sign != '-' && sign != ' ') return '#'
            if (sign != '+') { old = old?.plus(1); if (leftOld > 0) leftOld-- }
            if (sign != '-') { new = new?.plus(1); if (leftNew > 0) leftNew-- }
            return sign
        }
    }

    init {
        val state = Cursor()
        val text = patch.text
        val slices = patch.slices
        var slice = 0
        var offset = 0
        while (offset < text.length) {
            val end = text.indexOf('\n', offset).let { if (it == -1) text.length else it }
            if (slice < slices.size && slices.offset(slice) == offset) {
                checkpoints[offset] = state.copy()
                slice++
            }
            // Metadata only uses the start of the line. Do not materialize a very long code line.
            val line = text.substring(offset, minOf(end, offset + 4096)).trimEnd('\r')
            when (state.advance(line)) {
                '+' -> added++
                '-' -> removed++
                '#' -> if (line.fileMarker("+++") || (line.fileMarker("---") && file == null)) {
                    val name = line.drop(4).substringBefore('\t').trim()
                    if (name.isNotBlank() && name != "/dev/null") file = name
                }
            }
            // A large source line can span several lazy items. Its continuation
            // is never a new insertion, even if the first visible character is '+'.
            while (slice < slices.size && slices.offset(slice) <= end) {
                checkpoints[slices.offset(slice++)] = state.copy()
            }
            offset = end + 1
        }
    }

    data class Line(val old: Int?, val new: Int?, val sign: Char)

    fun lines(fragment: String, offset: Int): List<Line> {
        val state = checkpoints[offset]?.copy() ?: Cursor()
        var continuation = offset > 0 && patch.text.getOrNull(offset - 1) != '\n'
        return fragment.lineSequence().map { line ->
            val old = state.old
            val new = state.new
            if (continuation) {
                continuation = false
                Line(null, null, '#')
            } else {
                val sign = state.advance(line)
                Line(old?.takeIf { sign == '-' || sign == ' ' },
                    new?.takeIf { sign == '+' || sign == ' ' }, sign)
            }
        }.toList()
    }

    private companion object {
        val range = Regex("""^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@""")
        fun String.fileMarker(marker: String) = startsWith(marker) && getOrNull(3)?.isWhitespace() == true
    }
}
