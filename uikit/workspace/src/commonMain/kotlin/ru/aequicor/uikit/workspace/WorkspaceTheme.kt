package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPreferences
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.LocalAuroraPreferences
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.AuroraShapes
import ru.aequicor.uikit.tokens.auroraLightColors

/** Share one palette across all panes and menus in the same window. */
internal class WorkspaceRoles(colors: AuroraColors, corners: AuroraShapes = AuroraShapes()) {
    val shapes = WorkspaceShapeRoles(corners)
    val attachmentLayout = AttachmentLayoutRoles(colors)
    val authoringLayout = AuthoringLayoutRoles(colors)
    val connectionForm = ConnectionFormRoles(colors)
    val diagramEditorLayout = DiagramEditorLayoutRoles(colors)
    val diagramLayout = DiagramLayoutRoles(colors)
    val imageEditorLayout = ImageEditorLayoutRoles(colors)
    val markdownLayout = MarkdownLayoutRoles(colors)
    val quoteLayout = QuoteLayoutRoles(colors)
    val viewerLayout = ViewerLayoutRoles(colors)
    val workspaceChrome = WorkspaceChromeRoles(colors)
    val workspaceColors = WorkspaceColorsRoles(colors)
}

internal val LocalWorkspace = staticCompositionLocalOf { WorkspaceRoles(auroraLightColors()) }

@Composable
fun AuroraWorkspaceTheme(
    mode: ThemeMode,
    preferences: AuroraPreferences = LocalAuroraPreferences.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAuroraPreferences provides preferences) {
        AuroraTheme(mode) {
            val colors = Aurora.colors
            val shapes = Aurora.shapes
            val roles = remember(colors, shapes) { WorkspaceRoles(colors, shapes) }
            CompositionLocalProvider(LocalWorkspace provides roles, content = content)
        }
    }
}
