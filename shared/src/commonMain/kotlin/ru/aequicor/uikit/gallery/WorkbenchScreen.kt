package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.CodeBlock
import ru.aequicor.uikit.gallery.templates.DetailTemplate
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun WorkbenchScreen(
    component: ComponentSpec,
    onOpenComponent: (ComponentId) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var selectedTab by remember(component.id) { mutableIntStateOf(0) }
    val showUsagePreview = component.id == "dropdown-menu"
    DetailTemplate(
        title = component.title,
        description = component.description,
        tabs = listOf(AuroraStrings.PreviewTab.text, AuroraStrings.CodeTab.text),
        selectedTabIndex = selectedTab,
        onTabSelected = { selectedTab = it },
        modifier = modifier,
        compact = compact,
        footer = {
            Spacer(Modifier.height(Aurora.spacing.extraExtraLarge))
            WorkbenchNeighbours(component = component, onOpenComponent = onOpenComponent)
        },
    ) {
        if (selectedTab == 0) {
            if (showUsagePreview) Spacer(Modifier.height(8.dp))
            PreviewPanel(
                verticalPadding = if (showUsagePreview) 40.dp else 48.dp,
                chat = component.section == GallerySection.Agents,
            ) {
                component.content()
            }
            if (showUsagePreview) {
                Spacer(Modifier.height(8.dp))
                CodeBlock(code = component.snippet(), language = AuroraStrings.KotlinUsage.text, maxLines = 5)
                Spacer(Modifier.height(48.dp))
                DropdownMenuSetup()
            }
        } else {
            CodeBlock(code = component.snippet())
        }
    }
}

@Composable
private fun PreviewPanel(verticalPadding: Dp, chat: Boolean, content: @Composable () -> Unit) {
    val colors = Aurora.colors
    val frameShape = Aurora.shapes.extraLarge
    val stageShape = Aurora.shapes.large
    val frameColor = if (colors.isDark) colors.surfaceContainer else colors.surfaceInset
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(frameColor, frameShape)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (chat) Modifier.clip(stageShape).chatBackdrop()
                    else Modifier.background(colors.background, stageShape),
                )
                .padding(horizontal = if (chat) 8.dp else 16.dp, vertical = verticalPadding)
                .heightIn(min = 360.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun DropdownMenuSetup() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Aurora.colors.border))
    Spacer(Modifier.height(32.dp))
    Text(AuroraStrings.Setup.text, style = Aurora.typography.titleSmall, color = Aurora.colors.textPrimary)
    Spacer(Modifier.height(4.dp))
    Text(
        text = AuroraStrings.SetupDescription.text,
        style = Aurora.typography.body,
        color = Aurora.colors.textSecondary,
    )
    Spacer(Modifier.height(12.dp))
    CodeBlock(code = "implementation(project(\":shared\"))", language = "Gradle")
}

@Composable
private fun WorkbenchNeighbours(
    component: ComponentSpec,
    onOpenComponent: (ComponentId) -> Unit,
) {
    val index = GalleryCatalog.indexOf(component.id)
    val previous = GalleryCatalog.components.getOrNull(index - 1)
    val next = GalleryCatalog.components.getOrNull(index + 1)
    Row(modifier = Modifier.fillMaxWidth()) {
        previous?.let { target ->
            NeighbourLink(
                direction = AuroraStrings.Previous.text,
                target = target,
                icon = AuroraIcons.ChevronLeft,
                onOpenComponent = onOpenComponent,
            )
        }
        Spacer(Modifier.weight(1f))
        next?.let { target ->
            NeighbourLink(
                direction = AuroraStrings.Next.text,
                target = target,
                icon = AuroraIcons.ChevronRight,
                onOpenComponent = onOpenComponent,
            )
        }
    }
}

@Composable
private fun NeighbourLink(
    direction: String,
    target: ComponentSpec,
    icon: ImageVector,
    onOpenComponent: (ComponentId) -> Unit,
) {
    val colors = Aurora.colors
    Column(
        modifier = Modifier
            .clip(Aurora.shapes.medium)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                onOpenComponent(target.id)
            }
            .padding(Aurora.spacing.medium),
    ) {
        Text(
            text = direction,
            style = Aurora.typography.caption,
            color = colors.textTertiary,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = target.title,
                style = Aurora.typography.titleSmall,
                color = colors.textPrimary,
            )
        }
    }
}
