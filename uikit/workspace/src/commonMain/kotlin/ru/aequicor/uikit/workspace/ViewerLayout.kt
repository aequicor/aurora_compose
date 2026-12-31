package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object ViewerLayout : ViewerLayoutRoles(auroraLightColors()) {
    val current: ViewerLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.viewerLayout

    val DialogMargin = 16.dp
    val DialogWidth = 430.dp
    val DialogInset = 24.dp
    val DialogTitle = 20.sp
    val SectionGap = 20.dp
    val FieldRadius = 5.dp
    val ActionHeight = 36.dp
    val ActionSize = 13.sp
    val SectionInset = 18.dp
    val MultilineHeight = 60.dp
    val FieldHeight = 40.dp
}

open class ViewerLayoutRoles internal constructor(private val c: AuroraColors) {
    val Primary = c.primary
    val Scrim = Color.Black.copy(alpha = .28f)
}
