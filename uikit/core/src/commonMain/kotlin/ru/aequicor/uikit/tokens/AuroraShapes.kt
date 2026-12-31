package ru.aequicor.uikit.tokens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AuroraShapes(
    val extraSmall: Shape = RoundedCornerShape(6.dp),
    val small: Shape = RoundedCornerShape(8.dp),
    val medium: Shape = RoundedCornerShape(12.dp),
    val large: Shape = RoundedCornerShape(16.dp),
    val extraLarge: Shape = RoundedCornerShape(24.dp),
    val fieldPrefix: Shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
    val fieldChip: Shape = RoundedCornerShape(7.dp),
    val fieldPanel: Shape = RoundedCornerShape(20.dp),
    val suggestions: Shape = RoundedCornerShape(14.dp),
) {
    val pill: Shape = RoundedCornerShape(percent = 50)

    fun rounded(radius: Dp): Shape = RoundedCornerShape(radius)
}
