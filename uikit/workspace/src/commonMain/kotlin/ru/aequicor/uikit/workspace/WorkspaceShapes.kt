package ru.aequicor.uikit.workspace

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.tokens.AuroraShapes

/** Use semantic shapes for complete controls and explicit corners for joined panes. */
object WorkspaceShapes : WorkspaceShapeRoles(AuroraShapes()) {
    val current: WorkspaceShapeRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.shapes
}

open class WorkspaceShapeRoles internal constructor(private val shapes: AuroraShapes) {
    fun rounded(radius: Dp): Shape = when (radius) {
        6.dp -> shapes.extraSmall
        8.dp -> shapes.small
        12.dp -> shapes.medium
        16.dp -> shapes.large
        24.dp -> shapes.extraLarge
        else -> shapes.rounded(radius)
    }

    fun joined(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp,
    ): Shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
}
