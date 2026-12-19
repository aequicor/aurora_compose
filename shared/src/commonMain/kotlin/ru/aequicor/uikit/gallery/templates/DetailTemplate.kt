package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraTabs
import ru.aequicor.uikit.theme.Aurora

@Composable
fun DetailTemplate(
    title: String,
    description: String,
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val typography = Aurora.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.screenPadding),
    ) {
        Text(
            text = title,
            style = typography.display,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(spacing.small))
        Text(
            text = description,
            style = typography.body,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(spacing.extraLarge))
        AuroraTabs(
            tabs = tabs,
            selectedTabIndex = selectedTabIndex,
            onTabSelected = onTabSelected,
        )
        Spacer(Modifier.height(spacing.large))
        content()
        footer()
    }
}
