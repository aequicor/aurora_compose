package ru.aequicor.uikit.chat

/**
 * Revision-safe terminal text. Appending shares complete pages with older snapshots.
 * Only the small pending page is copied. A single initial log stays one String.
 */
internal class ConsoleBuffer private constructor(
    private val pages: List<String>,
    private val starts: IntArray,
    override val length: Int,
) : CharSequence {
    constructor(text: String) : this(listOf(text), intArrayOf(0), text.length)

    fun append(delta: String): ConsoleBuffer {
        val tail = pages.last()
        val merge = tail.length + delta.length <= 8192
        val updated = if (merge) pages.dropLast(1) + (tail + delta) else pages + delta
        return ConsoleBuffer(updated, if (merge) starts else starts + length, length + delta.length)
    }

    private fun pageAt(index: Int): Int {
        if (index >= starts.last()) return starts.lastIndex
        var low = 0
        var high = starts.lastIndex
        while (low + 1 < high) {
            val middle = (low + high) ushr 1
            if (starts[middle] <= index) low = middle else high = middle
        }
        return low
    }

    override fun get(index: Int): Char {
        val page = pageAt(index)
        return pages[page][index - starts[page]]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): String {
        require(startIndex in 0..endIndex && endIndex <= length)
        if (startIndex == endIndex) return ""
        val first = pageAt(startIndex)
        val last = pageAt(endIndex - 1)
        if (first == last) return pages[first].substring(startIndex - starts[first], endIndex - starts[first])
        return buildString(endIndex - startIndex) {
            for (i in first..last) {
                val start = (startIndex - starts[i]).coerceAtLeast(0)
                val end = (endIndex - starts[i]).coerceAtMost(pages[i].length)
                append(pages[i], start, end)
            }
        }
    }

    override fun toString(): String = if (pages.size == 1) pages.first() else pages.joinToString("")
}
