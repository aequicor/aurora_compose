package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraCompactButton
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun GalleryTopBar(
    compact: Boolean,
    onMenuClick: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (GalleryLanguage) -> Unit,
    modifier: Modifier = Modifier,
    rail: Boolean = false,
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
        AuroraIconButton(
            icon = when {
                compact -> AuroraIcons.Menu
                rail -> AuroraIcons.ChevronRight
                else -> AuroraIcons.ChevronLeft
            },
            contentDescription = when {
                compact -> AuroraStrings.OpenMenu.text
                rail -> Label("Развернуть панель", "Expand sidebar").text
                else -> Label("Свернуть панель", "Collapse sidebar").text
            },
            onClick = onMenuClick,
            shape = Aurora.shapes.pill,
        )
        Spacer(Modifier.width(spacing.small))
        BoxWithConstraints(Modifier.weight(1f)) {
            BrandRow(showName = maxWidth >= 128.dp)
        }
        LanguageRow(onLanguageChange)
        Spacer(Modifier.width(spacing.small))
        Box(Modifier.width(1.dp).height(16.dp).background(colors.border))
        Spacer(Modifier.width(spacing.small))
        ThemeRow(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
    }
}

@Composable
private fun BrandRow(showName: Boolean) {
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
                contentDescription = if (showName) null else AuroraStrings.AppName.text,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(14.dp),
            )
        }
        if (showName) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = AuroraStrings.AppName.text,
                maxLines = 1,
                style = Aurora.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun LanguageRow(onLanguageChange: (GalleryLanguage) -> Unit) {
    val current = LocalGalleryLanguage.current
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        GalleryLanguage.entries.forEach { language ->
            val active = language == current
            AuroraCompactButton(
                onClick = { onLanguageChange(language) },
                selected = active,
                shape = Aurora.shapes.pill,
                modifier = Modifier.semantics {
                    role = Role.RadioButton
                    contentDescription = language.nativeName
                    selected = active
                },
            ) { tint ->
                Text(language.code.uppercase(), style = Aurora.typography.caption, color = tint)
            }
        }
    }
}

@Composable
private fun ThemeRow(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        ThemeMode.entries.forEach { mode ->
            val active = themeMode == mode
            AuroraIconButton(
                icon = if (mode.isDark) AuroraIcons.Moon else AuroraIcons.Sun,
                contentDescription = if (mode.isDark) AuroraStrings.ThemeDark.text else AuroraStrings.ThemeLight.text,
                selected = active,
                shape = Aurora.shapes.pill,
                modifier = Modifier.semantics {
                    role = Role.RadioButton
                    selected = active
                },
                onClick = { onThemeModeChange(mode) },
            )
        }
    }
}
