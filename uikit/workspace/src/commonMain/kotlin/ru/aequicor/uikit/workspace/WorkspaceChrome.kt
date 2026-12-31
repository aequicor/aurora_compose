package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object WorkspaceChrome : WorkspaceChromeRoles(auroraLightColors()) {
    val current: WorkspaceChromeRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.workspaceChrome

    val SidebarMinWidth = 192.dp
    val EditTarget = 24.dp
    val EditLabelGap = 7.dp
    val EngineParametersWidth = 394.dp
    val McpStatusDot = 7.dp
    val MessageMenuWidth = 224.dp
    val ThinkingMinWidth = 320.dp
}

open class WorkspaceChromeRoles internal constructor(private val c: AuroraColors) {
    val RootProjectInk = c.textPrimary
}
