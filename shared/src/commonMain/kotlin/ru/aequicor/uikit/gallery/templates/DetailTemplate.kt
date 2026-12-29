package ru.aequicor.uikit.gallery.templates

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    compact: Boolean = false,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val typography = Aurora.typography
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()
                .padding(
                    start = if (compact) spacing.large else spacing.screenPadding,
                    end = if (compact) spacing.large else spacing.screenPadding,
                    top = spacing.large,
                    bottom = spacing.extraExtraLarge,
                ),
        ) {
            Text(
                text = title,
                style = typography.display,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(spacing.small))
            Text(
                text = description,
                style = typography.bodyLarge,
                color = colors.textSecondary,
                modifier = Modifier.widthIn(max = 576.dp),
            )
            Spacer(Modifier.height(spacing.large))
            AuroraTabs(
                tabs = tabs,
                selectedTabIndex = selectedTabIndex,
                onTabSelected = onTabSelected,
            )
            Spacer(Modifier.height(spacing.medium))
            content()
            footer()
        }
    }
}
