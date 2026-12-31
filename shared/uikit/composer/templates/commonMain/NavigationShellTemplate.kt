package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.DrawerTransition
import ru.aequicor.uikit.motion.ScrimTransition
import ru.aequicor.uikit.motion.sidebarViewport
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.primitives.LocalFocusNavigation

@Composable
fun NavigationShellTemplate(
    isDrawerOpen: Boolean,
    onDrawerOpenChange: (Boolean) -> Unit,
    sidebar: @Composable (compact: Boolean) -> Unit,
    topBar: @Composable (compact: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    rail: Boolean = false,
    onRailChange: (Boolean) -> Unit = {},
    content: @Composable (compact: Boolean) -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompact = maxWidth < 768.dp
        // Keep shortcuts reachable before the first Tab and when the focused
        // search field is removed on the way to the icon rail.
        val shellFocus = remember { FocusRequester() }
        val navigation = LocalFocusNavigation.current
        LaunchedEffect(isCompact) {
            // The rich editor stays mounted when the drawer replaces the sidebar.
            // Moving focus to the shell would collapse its active selection.
            if (navigation?.editingRichText != true) shellFocus.requestFocus()
        }
        val shortcuts = Modifier.onPreviewKeyEvent { event ->
            if (navigation?.editingRichText == true || event.type != KeyEventType.KeyDown ||
                event.key != Key.B || event.isShiftPressed || event.isAltPressed ||
                event.isCtrlPressed == event.isMetaPressed
            ) return@onPreviewKeyEvent false
            shellFocus.requestFocus()
            if (isCompact) onDrawerOpenChange(!isDrawerOpen) else onRailChange(!rail)
            true
        }.onKeyEvent { event ->
            if (isCompact && isDrawerOpen && event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                onDrawerOpenChange(false)
                true
            } else false
        }.focusRequester(shellFocus).focusable()
        // Keep the same page in composition when the sidebar becomes a drawer.
        Column(Modifier.fillMaxSize().then(shortcuts)) {
            topBar(isCompact)
            Row(Modifier.fillMaxWidth().weight(1f)) {
                if (!isCompact) {
                    Box(Modifier.sidebarViewport(rail, spacing.sidebarWidth).fillMaxHeight()) {
                        sidebar(false)
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    content(isCompact)
                    if (isCompact) {
                        ScrimTransition(isDrawerOpen) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(colors.background.copy(alpha = 0.6f))
                                    .clickable { onDrawerOpenChange(false) },
                            )
                        }
                        DrawerTransition(isDrawerOpen) { sidebar(true) }
                    }
                }
            }
        }
    }
}
