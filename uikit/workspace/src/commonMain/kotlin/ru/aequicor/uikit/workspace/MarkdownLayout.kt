package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object MarkdownLayout : MarkdownLayoutRoles(auroraLightColors()) {
    val current: MarkdownLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.markdownLayout

    val PageInset = 24.dp
    val MarginMin = 20.dp
    val ColumnMin = 1.dp
    val SplitOffset = 5.dp
    val SplitTarget = 10.dp
    val ResizeBreakpoint = 400.dp
    val HandleOffset = 12.dp
    val HandleRadius = 2.dp
    val SourceSize = 14.sp
    val SourceLine = 26.sp
    val NumberSize = 12.sp
    val SourceInset = 16.dp
    val SourceTop = 32.dp
    val GutterWidth = 40.dp
    val NumberEnd = 24.dp
    val ScrollTarget = 6.dp
    val ScrollWidth = 4.dp
    val BodySize = 16.sp
    val BodyLine = 22.sp
    val PageTop = 38.dp
    val TitleSize = 34.sp
    val TitleLine = 41.sp
    val HeadingSize = 22.sp
    val HeadingLine = 26.sp
    val SubheadingSize = 19.sp
    val SubheadingLine = 24.sp
    val HeadingGap = 14.dp
    val SubtitleSize = 17.sp
    val SubtitleLine = 20.sp
    val LinkSize = 14.sp
    val LinkPadding = 28.dp
    val LinkHeight = 25.sp
    val LinkRadius = 4.dp
    val PreviewHeader = 38.dp
    val PreviewInset = 16.dp
    val PreviewWidth = 520.dp
    val PreviewHeight = 340.dp
    val ToolbarHeight = 39.dp
    val ToolbarInset = 16.dp
    val ToolbarTitle = 16.sp
    val ModeInset = 2.dp
    val ModeGap = 2.dp
    val ModeIcon = 20.dp
    val ModeWidth = 36.dp
    val ModeHeight = 28.dp
    val SaveMenuWidth = 240.dp
    val SaveWidth = 59.dp
    val SaveHeight = 32.dp
    val SaveIcon = 17.dp
    val SaveGap = 7.dp
}

open class MarkdownLayoutRoles internal constructor(private val c: AuroraColors) {
    val LinkInk = c.brandLapis
    val LinkFill = c.chatLink.copy(alpha = .12f)
}
