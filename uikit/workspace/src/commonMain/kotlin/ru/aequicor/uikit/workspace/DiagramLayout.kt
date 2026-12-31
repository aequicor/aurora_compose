package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object DiagramLayout : DiagramLayoutRoles(auroraLightColors()) {
    val current: DiagramLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.diagramLayout

    val NarrowWidth = 1100.dp
    val TreeWidth = 252.dp
    val SourceWidth = 396.dp
    val SplitWidth = 7.dp
    val TreeMin = 180.dp
    val TreeMax = 440.dp
    val SourceMin = 224.dp
    val SourceMax = 580.dp
    val NarrowSourceWidth = 320.dp
    val PaneHeader = 47.dp
    val TitleSize = 16.sp
    val FooterHeight = 51.dp
    val ToolbarInset = 16.dp
    val ZoomWidth = 164.dp
    val ZoomRadius = 4.dp
    val ZoomSize = 14.sp
    val SaveMenuWidth = 252.dp
    val SaveWidth = 125.dp
    val SaveInset = 17.dp
    val CanvasInset = 32.dp
    val WheelStep = 24.dp
    val EdgeStroke = 2.5.dp
    val RelationHeight = 36.dp
    val NodeHeight = 26.dp
    val NodeRadius = 4.dp
    val ToggleWidth = 22.dp
    val NodeGap = 5.dp
    val OutlineHeight = 29.dp
    val SourceLineHeight = 24.dp
    val IconGap = 7.dp
    val ToolbarHeight = 55.dp
    val NameInset = 5.dp
    val NarrowNameWidth = 142.dp
    val NameWidth = 176.dp
    val DividerHeight = 28.dp
    val DetailGap = 14.dp
    val DetailRadius = 6.dp
    val ExpandTarget = 18.dp
    val DetailSize = 10.sp
    val CodeSize = 13.sp
    val CodeLine = 24.sp
    val GutterWidth = 40.dp
    val NumberSize = 12.sp
    val ErrorRadius = 4.dp
    val StatusHeight = 32.dp
    val StatusSize = 11.sp
    val HandleHeight = 30.dp
    val HandleWidth = 3.dp
    val HandleRadius = 2.dp
}

open class DiagramLayoutRoles internal constructor(private val c: AuroraColors) {
    val DisabledInk = c.textTertiary
    val DisabledFill = c.surfaceInset
    val HoverFill = c.navigationHover
    val Highlight = c.warning.copy(alpha = .13f)
    val Selection = c.primary.copy(alpha = .15f)
    val SyntaxError = c.danger
    val SyntaxString = c.success
    val SyntaxNumber = c.warning
}
