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
object ConnectionForm : ConnectionFormRoles(auroraLightColors()) {
    val current: ConnectionFormRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.connectionForm

    val LabelSize = 12.sp
    val RowHeight = 40.dp
    val CellHeight = 42.dp
    val ApprovalWidth = 440.dp
    val ApprovalTop = 22.dp
    val ApprovalBottom = 20.dp
    val ApprovalTitle = 17.sp
    val CancelWidth = 84.dp
    val ActionHeight = 40.dp
    val ApproveWidth = 168.dp
    val LabelWidth = 84.dp
    val LineHeight = 43.dp
    val LabelLine = 14.sp
    val CellInset = 14.dp
    val TitleSize = 16.sp
    val TextSize = 13.sp
    val TextLine = 18.sp
}

open class ConnectionFormRoles internal constructor(private val c: AuroraColors) {
    val Scrim = Color.Black.copy(alpha = .28f)
    val TransportFill = c.navigationHover
    val TransportSelected = c.navigationSelected
}
