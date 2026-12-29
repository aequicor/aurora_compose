package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.components.CodeBlock
import ru.aequicor.uikit.gallery.motion.MotionPlayer
import ru.aequicor.uikit.gallery.templates.DetailTemplate
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.effects.hoverAction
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
    var expanded by remember(component.id) { mutableStateOf(false) }
    val page = component.page
    val preview = remember(component.id) { androidx.compose.runtime.movableContentOf { component.content() } }
    if (expanded) {
        Column(modifier.fillMaxSize().padding(Aurora.spacing.large)) {
            AuroraButton(Label("К документации", "Back to docs").text, { expanded = false })
            Spacer(Modifier.height(Aurora.spacing.medium))
            Box(Modifier.weight(1f).fillMaxWidth()) { preview() }
        }
        return
    }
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
            if (page.stage == Stage.Screen) {
                AuroraButton(Label("Развернуть экран", "Expand screen").text, { expanded = true },
                    style = AuroraButtonStyle.Secondary)
                Spacer(Modifier.height(12.dp))
            }
            PreviewPanel(page.stage, preview)
            val source = component.motionSource
            if (source != null) {
                Heading(Label("Раскадровка", "Storyboard"))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MotionPlayer(source.id, requireNotNull(source.page.spec?.motion).scenarios)
                }
            } else {
                if (component.section == GallerySection.Motion) {
                    Heading(Label("Анимации компонентов", "Component motion"))
                    GalleryCatalog.bySection(GallerySection.Motion).filter { it.motionSource != null }.forEach { entry ->
                        Text(entry.title, color = Aurora.colors.primary,
                            modifier = Modifier.fillMaxWidth().hoverAction(Aurora.shapes.small) { onOpenComponent(entry.id) }.padding(10.dp))
                    }
                }
                Heading(Label("Использование", "Usage"))
                CodeBlock(component.snippet(), language = AuroraStrings.KotlinUsage.text, maxLines = 8)
                page.spec?.let { Documentation(component.id, it, onOpenComponent) }
            }
            if (page.setup) SetupInstructions()
            if (page.related.isNotEmpty()) {
                Heading(Label("См. также", "Related"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    page.related.forEach { id ->
                        GalleryCatalog.find(id)?.let { other ->
                            AuroraButton(other.title, { onOpenComponent(id) }, style = AuroraButtonStyle.Secondary)
                        }
                    }
                }
            }
        } else {
            CodeBlock(code = component.snippet())
        }
    }
}

@Composable
private fun PreviewPanel(stage: Stage, content: @Composable () -> Unit) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.large
    val base = Modifier.fillMaxWidth().clip(shape).border(1.dp, colors.border, shape)
    val frame = when (stage) {
        Stage.Chat -> base.chatBackdrop().padding(vertical = 28.dp, horizontal = 8.dp)
        Stage.Screen -> base.height(540.dp)
        Stage.Input -> base.background(colors.background).padding(horizontal = 16.dp, vertical = 26.dp)
        Stage.Grid -> base.padding(16.dp)
        Stage.Popup -> base.padding(vertical = 40.dp)
        Stage.Component -> base.background(colors.background).padding(horizontal = 16.dp, vertical = 32.dp)
    }
    Box(frame.heightIn(min = 140.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Heading(label: Label) {
    Text(label.text, Modifier.padding(top = 26.dp, bottom = 12.dp), color = Aurora.colors.textPrimary,
        style = Aurora.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
}

@Composable
private fun Documentation(id: String, spec: Specification, navigate: (ComponentId) -> Unit) {
    Heading(Label("Спецификация", "Specification"))
    val rows = listOfNotNull(
        Label("Анатомия", "Anatomy") to spec.anatomy,
        Label("Варианты", "Variants") to spec.variants,
        Label("Состояния", "States") to spec.states,
        Label("Поведение", "Behavior") to spec.behavior,
        spec.input?.let { Label("Ввод", "Input") to it },
        spec.keyboard?.let { Label("Клавиатура", "Keyboard") to it },
        spec.placement?.let { Label("Положение", "Placement") to it },
        Label("Доступность", "Accessibility") to spec.accessibility,
    )
    for ((name, body) in rows) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Aurora.colors.border))
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name.text, Modifier.width(152.dp), color = Aurora.colors.textPrimary,
                style = Aurora.typography.label.copy(fontWeight = FontWeight.Medium))
            Text(body.text, Modifier.widthIn(min = 180.dp).weight(1f),
                color = Aurora.colors.textSecondary, style = Aurora.typography.body)
        }
    }
    spec.motion?.let {
        Heading(Label("Анимация", "Motion"))
        Text(it.description.text, color = Aurora.colors.textSecondary, style = Aurora.typography.body)
        if (it.scenarios.isNotEmpty()) {
            Text(Label("Открыть в разделе «Анимации» →", "Open in Motion →").text,
                style = Aurora.typography.label, color = Aurora.colors.primary,
                modifier = Modifier.hoverAction(Aurora.shapes.small) { navigate("motion-$id") }.padding(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { MotionPlayer(id, it.scenarios) }
        }
    }
    Heading(Label("Токены", "Tokens"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        spec.tokens.forEach {
            Text(it.path, style = Aurora.typography.code, color = Aurora.colors.primary,
                modifier = Modifier.background(Aurora.colors.navigationSelected, Aurora.shapes.small)
                    .padding(horizontal = 10.dp, vertical = 6.dp))
        }
    }
    Heading(Label("API"))
    spec.api.split(" · ").forEach {
        Text(it, style = Aurora.typography.code, color = Aurora.colors.textSecondary, modifier = Modifier.padding(vertical = 4.dp))
    }
}

@Composable
private fun SetupInstructions() {
    Spacer(Modifier.height(28.dp))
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
                modifier = Modifier.weight(1f),
                icon = AuroraIcons.ChevronLeft,
                onOpenComponent = onOpenComponent,
            )
        }
        Spacer(Modifier.width(12.dp))
        next?.let { target ->
            NeighbourLink(
                direction = AuroraStrings.Next.text,
                target = target,
                modifier = Modifier.weight(1f),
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
    modifier: Modifier,
    onOpenComponent: (ComponentId) -> Unit,
) {
    val colors = Aurora.colors
    Column(
        modifier = modifier
            .hoverAction(Aurora.shapes.medium) { onOpenComponent(target.id) }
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
