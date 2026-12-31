package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/** Compatibility entry point for clients of :shared. New consumers use the templates module. */
@Composable
fun DetailTemplate(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    actions: @Composable () -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
    tabLabelWidths: List<Dp> = emptyList(),
    content: @Composable ColumnScope.() -> Unit,
) = ru.aequicor.uikit.templates.DetailTemplate(
    tabs, selectedTabIndex, onTabSelected, modifier, compact, actions, footer, tabLabelWidths, content,
)
