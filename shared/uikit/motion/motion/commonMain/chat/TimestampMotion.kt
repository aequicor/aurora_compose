package ru.aequicor.uikit.motion

import androidx.compose.ui.util.lerp

/**
 * The time can move from a footer into the last line while a work panel widens.
 * Travel horizontally until the text clears, then lift the stamp and retire the
 * footer together. Both directions follow the same path, including reversals.
 */
internal data class TimestampMotion(val width: Int, val lift: Float) {
    fun top(footerY: Int, inlineY: Int) = lerp(footerY, inlineY, lift)
    fun footerHeight(height: Int) = lerp(height, 0, lift)
}

internal fun timestampMotion(closed: Int, open: Int, inlineAt: Int?, progress: Float): TimestampMotion {
    if (inlineAt == null || inlineAt > open || inlineAt <= closed) {
        val inline = inlineAt != null && inlineAt <= closed
        return TimestampMotion(lerp(closed, open, progress), if (inline) 1f else 0f)
    }
    // The shortest panel is 40 dp tall and the time row occupies 20 dp. Keep
    // at least two thirds of the reveal for removing the row without a height dip.
    val clearAt = minOf((inlineAt - closed).toFloat() / (open - closed), 1f / 3f)
    if (progress <= clearAt) {
        return TimestampMotion(lerp(closed, inlineAt, progress / clearAt), 0f)
    }
    val lift = (progress - clearAt) / (1f - clearAt)
    return TimestampMotion(lerp(inlineAt, open, lift), lift)
}
