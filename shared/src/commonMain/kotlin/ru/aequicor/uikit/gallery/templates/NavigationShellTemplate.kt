package ru.aequicor.uikit.gallery.templates

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Compatibility entry point for clients of :shared. New consumers use the templates module. */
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
) = ru.aequicor.uikit.templates.NavigationShellTemplate(
    isDrawerOpen, onDrawerOpenChange, sidebar, topBar, modifier, rail, onRailChange, content,
)
