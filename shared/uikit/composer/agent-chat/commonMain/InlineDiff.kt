package ru.aequicor.uikit.chat

import ru.aequicor.uikit.primitives.markdown.characterBoundary

private val codeToken = Regex("""[\p{L}\p{N}_]+|.""")

/** UTF-16 ranges within one side of a replacement. Strip the common edges before
 * comparing the middle so a small insertion in a long line stays linear. */
internal fun changedCharacters(old: String, new: String, removed: Boolean): List<IntRange> {
    val start = old.commonPrefixWith(new).length
    val suffix = old.substring(start).commonSuffixWith(new.substring(start)).length
    val a = old.length - suffix - start
    val b = new.length - suffix - start
    val source = if (removed) old else new
    val result = mutableListOf<IntRange>()
    fun mark(from: Int, until: Int) {
        if (from == until) return
        val left = source.characterBoundary(start + from, -1)
        val right = source.characterBoundary(start + until)
        val last = result.lastOrNull()
        if (last != null && last.last + 1 >= left) {
            result[result.lastIndex] = last.first until maxOf(right, last.last + 1)
        } else result += left until right
    }
    // Bound both memory and work for generated code and minified files.
    if (a == 0 || b == 0 || a.toLong() * b > 65536) {
        mark(0, if (removed) a else b)
        return result
    }
    // Use the same token alignment for both sides. A renamed identifier should
    // not turn into alternating stripes just because it shares a few letters.
    fun tokens(text: String, length: Int) = codeToken.findAll(text.substring(start, start + length)).toList()
    val left = tokens(old, a)
    val right = tokens(new, b)
    val stride = right.size + 1
    val lengths = IntArray((left.size + 1) * stride)
    fun matches(i: Int, j: Int) = left[i].value == right[j].value
    for (i in left.indices.reversed()) for (j in right.indices.reversed()) {
        val p = i * stride + j
        lengths[p] = if (matches(i, j)) 1 + lengths[p + stride + 1]
            else maxOf(lengths[p + stride], lengths[p + 1])
    }
    var i = 0
    var j = 0
    var from = 0
    while (i < left.size && j < right.size) {
        val p = i * stride + j
        if (matches(i, j)) {
            val token = if (removed) left[i] else right[j]
            mark(from, token.range.first)
            from = token.range.last + 1
            i++
            j++
        } else if (lengths[p + stride] >= lengths[p + 1]) i++ else j++
    }
    mark(from, if (removed) a else b)
    return result
}
