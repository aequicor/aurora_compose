package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object DiagramEditorLayout : DiagramEditorLayoutRoles(auroraLightColors()) {
    val current: DiagramEditorLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.diagramEditorLayout

    val HeaderBreakpoint = 1040.dp
    val HeaderHeight = 52.dp
    val CompactHeaderHeight = 44.dp
    val ViewBarHeight = 36.dp
    val FooterHeight = 44.dp
    val ToolSettingsHeight = 60.dp
    val GutterMinWidth = 44.dp
    val GutterInset = 8.dp
    val SourceStartInset = 12.dp
    val SourceEndInset = 20.dp
    val SourceTopInset = 12.dp
    val SourceBottomInset = 24.dp
    val ToolFieldWidth = 168.dp
    val ToolNarrowFieldWidth = 104.dp
    val ToolMessageFieldWidth = 236.dp
    val ToolActionWidth = 104.dp
    val ToolMarkSize = 22.dp
    const val SplitMinFraction = 0.3f
    const val SplitMaxFraction = 0.7f
    val SplitterWidth = 8.dp
    val SplitterLineWidth = 2.dp
    val PreviewInset = 20.dp
    val PreviewStatusInset = 12.dp
    val PreviewStatusRadius = 8.dp
    val PreviewGridStep = 24.dp
    const val PreviewMinScale = 0.25f
    const val PreviewMaxScale = 4f
    const val PreviewInitialScale = 1f
    const val PreviewBasePixelScale = 2f
    const val PreviewMaxPixelScale = 6f
    const val PreviewScaleThreshold = 0.25f
    const val PreviewRefreshDelayMs = 350L
    const val SourceRefreshDelayMs = 420L
    const val TypingHistoryWindowMs = 900L
    const val MaxSourceLength = 32_768
    const val HistoryLimit = 100
    val ChangedDot = 5.dp
    val SourceMetaSize = 11.sp
    val SourceMetaLine = 14.sp
    val SourceMetaPad = 2.dp
}

open class DiagramEditorLayoutRoles internal constructor(private val c: AuroraColors) {
    val SourceSurface = c.surfaceContainer
    val PreviewSurface = c.surfaceContainer
    val GutterDivider = c.border
    val PreviewStatusSurface = c.surfaceInset
    val PreviewErrorSurface = c.danger.copy(alpha = .09f)
    val SplitHandle = c.borderStrong
    val SplitHandleActive = c.primary
    val PlaceholderInk = c.textTertiary
    val LineNumberInk = c.textTertiary
}
