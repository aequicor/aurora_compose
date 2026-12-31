package ru.aequicor.uikit.primitives.markdown

/** Keep a programmatic cut out of surrogate pairs, combining marks, CRLF,
 * emoji modifiers and joined emoji. Native text navigation still belongs to Compose. */
internal fun String.characterBoundary(offset: Int, direction: Int = 1): Int {
    require(direction == 1 || direction == -1)
    var index = offset.coerceIn(0, length)
    while (index in 1 until length) {
        val previous = this[index - 1]
        val current = this[index]
        val joined = when {
            previous.isHighSurrogate() && current.isLowSurrogate() -> true
            previous == '\r' && current == '\n' -> true
            current == '\uD83C' && isFlagPair(index) -> true
            previous == '\u200D' || current == '\u200D' -> true
            current == '\uD83C' && index + 1 < length && this[index + 1] in '\uDFFB'..'\uDFFF' -> true
            else -> current.category == CharCategory.NON_SPACING_MARK ||
                current.category == CharCategory.COMBINING_SPACING_MARK ||
                current.category == CharCategory.ENCLOSING_MARK
        }
        if (!joined) break
        index += direction
    }
    return index
}

// Regional indicators pair from the start of a run. Two neighbouring flags
// must stay independently editable.
private fun String.isFlagPair(index: Int): Boolean {
    fun indicator(at: Int) = at >= 0 && at + 1 < length && this[at] == '\uD83C' &&
        this[at + 1] in '\uDDE6'..'\uDDFF'
    if (!indicator(index)) return false
    var count = 0
    var before = index - 2
    while (indicator(before)) {
        count++
        before -= 2
    }
    return count % 2 == 1
}
