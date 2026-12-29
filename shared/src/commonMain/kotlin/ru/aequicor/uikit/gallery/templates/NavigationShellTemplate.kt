package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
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
import ru.aequicor.uikit.motion.sidebarWidth
import ru.aequicor.uikit.theme.Aurora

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
        LaunchedEffect(isCompact) { shellFocus.requestFocus() }
        val shortcuts = Modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            if (event.key != Key.B || !(event.isCtrlPressed || event.isMetaPressed)) return@onPreviewKeyEvent false
            shellFocus.requestFocus()
            if (isCompact) onDrawerOpenChange(!isDrawerOpen) else onRailChange(!rail)
            true
        }.onKeyEvent { event ->
            if (isCompact && isDrawerOpen && event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                onDrawerOpenChange(false)
                true
            } else false
        }.focusRequester(shellFocus).focusable()
        if (isCompact) {
            Box(Modifier.fillMaxSize().then(shortcuts)) {
                Column(Modifier.fillMaxSize()) {
                    topBar(true)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        content(true)
                        ScrimTransition(isDrawerOpen) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(colors.background.copy(alpha = 0.6f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        onDrawerOpenChange(false)
                                    },
                            )
                        }
                        DrawerTransition(isDrawerOpen) {
                            sidebar(true)
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().then(shortcuts)) {
                topBar(false)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Box(
                        Modifier
                            .width(sidebarWidth(rail, spacing.sidebarWidth))
                            .fillMaxHeight(),
                    ) {
                        sidebar(false)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        content(false)
                    }
                }
            }
        }
    }
}
