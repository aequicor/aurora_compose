package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraCompactButton
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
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
    title: String? = null,
    localizedTitle: Label? = null,
    onPaletteChange: ((AuroraPalette) -> Unit)? = null,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    BoxWithConstraints(
        modifier.fillMaxWidth().background(colors.background)
            .padding(horizontal = if (compact) spacing.large else spacing.screenPadding),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(spacing.headerHeight),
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
                    rail -> AuroraStrings.ExpandSidebar.text
                    else -> AuroraStrings.CollapseSidebar.text
                },
                onClick = onMenuClick,
                shape = Aurora.shapes.pill,
            )
            Spacer(Modifier.width(spacing.small))
            BoxWithConstraints(Modifier.weight(1f)) {
                val available = maxWidth
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onPaletteChange == null || available >= 78.dp) {
                        BrandRow(showName = available >= if (onPaletteChange == null) 144.dp else 198.dp)
                        if (onPaletteChange != null) Spacer(Modifier.width(spacing.small))
                    }
                    if (onPaletteChange != null) PalettePicker(available < 282.dp, onPaletteChange)
                }
            }
            LanguageRow(onLanguageChange, compact = this@BoxWithConstraints.maxWidth < 400.dp)
            Spacer(Modifier.width(spacing.small))
            Box(Modifier.width(1.dp).height(16.dp).background(colors.border))
            Spacer(Modifier.width(spacing.small))
            ThemeRow(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
        }
        val titleText = localizedTitle?.text ?: title
        if (titleText != null) {
            // Symmetric space keeps the title centered even when the two control groups differ.
            val stacked = maxWidth < 880.dp
            val side = if (stacked) 0.dp else 312.dp
            val placement = if (stacked) Modifier.padding(top = spacing.headerHeight)
                else Modifier.align(Alignment.Center).padding(horizontal = side)
            val style = Aurora.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
            val minHeight = localizedTitle?.tallestLabel(style, maxWidth - side * 2) ?: 0.dp
            Text(
                text = titleText,
                modifier = placement.fillMaxWidth().testTag("toolbar-title").semantics { heading() }
                    .heightIn(min = minHeight).wrapContentHeight(),
                style = style,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
        }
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
private fun LanguageRow(onLanguageChange: (GalleryLanguage) -> Unit, compact: Boolean) {
    val current = LocalGalleryLanguage.current
    val shortcuts = if (compact) listOf(GalleryLanguage.Russian, GalleryLanguage.English) else GalleryLanguage.entries
    Row(
        modifier = Modifier.selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        shortcuts.forEach { language ->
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
        if (compact) {
            val label = AuroraStrings.Language.text
            Box {
                AuroraDropdownMenu {
                    AuroraDropdownMenuTrigger(
                        text = if (current in shortcuts) "…" else current.code.uppercase(),
                        style = AuroraDropdownMenuTriggerStyle.Underlined,
                        modifier = Modifier.width(64.dp).testTag("language-menu").semantics {
                            contentDescription = "$label, ${current.nativeName}"
                        },
                    )
                    AuroraDropdownMenuContent(Modifier.width(180.dp), align = AuroraDropdownMenuAlign.End) {
                        AuroraDropdownMenuRadioGroup(current.code, { code ->
                            GalleryLanguage.fromCode(code)?.let(onLanguageChange)
                        }) {
                            for (language in GalleryLanguage.entries) {
                                AuroraDropdownMenuRadioItem(language.nativeName, language.code, closeOnSelect = true)
                            }
                        }
                    }
                }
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
