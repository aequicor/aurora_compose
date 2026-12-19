package ru.aequicor.uikit.gallery

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.components.AuroraBadge
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.toMillisInt

private data class SidebarItem(
    val route: GalleryRoute,
    val label: String,
)

private val catalogSections = listOf(
    GallerySection.Agents,
    GallerySection.Components,
    GallerySection.Foundation,
    GallerySection.Templates,
    GallerySection.Illustrations,
)

@Composable
fun GallerySidebar(
    selectedRoute: GalleryRoute,
    onNavigate: (GalleryRoute) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(spacing.sidebarWidth)
            .background(colors.surface)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.large, vertical = spacing.medium),
    ) {
        BrandRow()
        Spacer(Modifier.height(spacing.medium))
        ThemeRow(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
        Spacer(Modifier.height(spacing.extraLarge))
        SidebarSection(
            title = GallerySection.Intro.title,
            items = listOf(
                SidebarItem(GalleryRoute.Catalog, AuroraStrings.home),
                SidebarItem(GalleryRoute.Component(initialComponentId), AuroraStrings.initialComponent),
            ),
            selectedRoute = selectedRoute,
            onNavigate = onNavigate,
        )
        catalogSections.forEach { section ->
            val items = GalleryCatalog.bySection(section).map { component ->
                SidebarItem(GalleryRoute.Component(component.id), component.title)
            }
            SidebarSection(
                title = section.title,
                items = items,
                count = items.size,
                selectedRoute = selectedRoute,
                onNavigate = onNavigate,
            )
        }
    }
}

@Composable
private fun BrandRow() {
    val colors = Aurora.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(colors.primaryContainer, Aurora.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AuroraIcons.Sparkles,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(Aurora.spacing.small))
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

@Composable
private fun SidebarSection(
    title: String,
    items: List<SidebarItem>,
    selectedRoute: GalleryRoute,
    onNavigate: (GalleryRoute) -> Unit,
    count: Int? = null,
) {
    val colors = Aurora.colors
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title.uppercase(),
                style = Aurora.typography.caption.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                ),
                color = colors.textTertiary,
            )
            if (count != null) {
                Spacer(Modifier.width(6.dp))
                AuroraBadge(text = count.toString())
            }
        }
        Spacer(Modifier.height(Aurora.spacing.small))
        items.forEach { item ->
            SidebarRow(
                item = item,
                selected = item.route == selectedRoute,
                onClick = { onNavigate(item.route) },
            )
        }
        Spacer(Modifier.height(Aurora.spacing.large))
    }
}

@Composable
private fun SidebarRow(
    item: SidebarItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val background by animateColorAsState(
        targetValue = when {
            selected -> colors.surfaceContainer
            isHovered -> colors.surfaceInset
            else -> colors.surface.copy(alpha = 0f)
        },
        animationSpec = tween(motion.fast.toMillisInt()),
        label = "sidebarRowBackground",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Aurora.shapes.small)
            .background(background)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.label,
            style = Aurora.typography.bodySmall,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}
