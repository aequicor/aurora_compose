package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraTabs
import ru.aequicor.uikit.theme.Aurora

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
) {
    val spacing = Aurora.spacing
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 1088.dp).fillMaxWidth()
                .padding(
                    start = if (compact) spacing.large else spacing.screenPadding,
                    end = if (compact) spacing.large else spacing.screenPadding,
                    top = spacing.large,
                    bottom = spacing.extraExtraLarge,
                ),
        ) {
            if (tabs.isNotEmpty()) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    AuroraTabs(
                        tabs = tabs,
                        labelWidths = tabLabelWidths,
                        compact = compact,
                        selectedTabIndex = selectedTabIndex,
                        onTabSelected = onTabSelected,
                    )
                    actions()
                }
                Spacer(Modifier.height(spacing.large))
            }
            content()
            footer()
        }
    }
}
