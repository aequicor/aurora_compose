package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun GalleryTopBar(
    compact: Boolean,
    onMenuClick: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.headerHeight)
            .background(colors.background)
            .padding(horizontal = if (compact) spacing.large else spacing.screenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compact) {
            AuroraIconButton(
                icon = AuroraIcons.Menu,
                contentDescription = AuroraStrings.openMenu,
                onClick = onMenuClick,
                shape = Aurora.shapes.pill,
            )
            Spacer(Modifier.width(spacing.small))
        }
        BrandRow()
        Spacer(Modifier.weight(1f))
        ThemeRow(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
    }
}

@Composable
private fun BrandRow() {
    val colors = Aurora.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(colors.primaryContainer, Aurora.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AuroraIcons.Sparkles,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = AuroraStrings.appName,
            style = Aurora.typography.titleSmall,
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun ThemeRow(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall)) {
        ThemeMode.entries.forEach { mode ->
            AuroraIconButton(
                icon = mode.icon(),
                contentDescription = mode.label(),
                onClick = { onThemeModeChange(mode) },
                selected = mode == themeMode,
                shape = Aurora.shapes.pill,
            )
        }
    }
}

private fun ThemeMode.icon(): ImageVector = when (this) {
    ThemeMode.Light -> AuroraIcons.Sun
    ThemeMode.Dark -> AuroraIcons.Moon
    ThemeMode.Aurora -> AuroraIcons.Aurora
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.Light -> AuroraStrings.themeLight
    ThemeMode.Dark -> AuroraStrings.themeDark
    ThemeMode.Aurora -> AuroraStrings.themeAurora
}
