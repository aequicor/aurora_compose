package ru.aequicor.uikit.gallery

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.theme.Aurora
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
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(spacing.sidebarWidth)
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(
                start = spacing.screenPadding,
                end = spacing.large,
                top = spacing.large,
                bottom = spacing.extraLarge,
            ),
    ) {
        SidebarSection(
            title = GallerySection.Intro.title,
            items = listOf(
                SidebarItem(GalleryRoute.Catalog, AuroraStrings.Home.text),
                SidebarItem(GalleryRoute.Component(initialComponentId), AuroraStrings.InitialComponent.text),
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
private fun SidebarSection(
    title: String,
    items: List<SidebarItem>,
    selectedRoute: GalleryRoute,
    onNavigate: (GalleryRoute) -> Unit,
    count: Int? = null,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    Column {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .height(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title.uppercase(),
                style = Aurora.typography.caption.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.55.sp,
                    lineHeight = 16.sp,
                ),
                color = colors.textSecondary,
            )
            if (count != null) {
                Spacer(Modifier.width(spacing.small))
                SidebarCountBadge(count = count)
            }
        }
        Spacer(Modifier.height(6.dp))
        items.forEach { item ->
            SidebarRow(
                item = item,
                selected = item.route == selectedRoute,
                onClick = { onNavigate(item.route) },
            )
        }
        Spacer(Modifier.height(spacing.extraLarge))
    }
}

@Composable
private fun SidebarCountBadge(count: Int) {
    val colors = Aurora.colors
    Box(
        modifier = Modifier
            .height(16.dp)
            .defaultMinSize(minWidth = 16.dp)
            .background(colors.surfaceInset, Aurora.shapes.pill)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            style = Aurora.typography.caption.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 11.sp,
            ),
            color = colors.textSecondary,
        )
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
            selected && isHovered -> colors.navigationSelectedHover
            selected -> colors.navigationSelected
            isHovered -> colors.navigationHover
            else -> colors.background.copy(alpha = 0f)
        },
        animationSpec = tween(motion.fast.toMillisInt()),
        label = "sidebarRowBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected || isHovered) colors.textPrimary else colors.textSecondary,
        animationSpec = tween(motion.fast.toMillisInt()),
        label = "sidebarRowText",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Aurora.shapes.extraSmall)
            .background(background)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.label,
            style = Aurora.typography.label,
            color = textColor,
            maxLines = 1,
        )
    }
}
