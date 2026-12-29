package ru.aequicor.uikit.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class FieldBorder { Outline, Underline, None }

/** Tab and Shift+Tab always show just the caret. ClickFill opts into a pointer-only fill. */
enum class FieldFocus { CaretOnly, ClickFill }

@Immutable
data class AuroraFocus(
    val ringWidth: Dp = AuroraDepth.focusRing,
    val outlinedBorder: FieldBorder = FieldBorder.Outline,
    val materialBorder: FieldBorder = FieldBorder.Underline,
    val plainBorder: FieldBorder = FieldBorder.None,
    val fieldFocus: FieldFocus = FieldFocus.CaretOnly,
    val underlinedBorder: FieldBorder = FieldBorder.Underline,
) {
    init { require(ringWidth > 0.dp) }
}
