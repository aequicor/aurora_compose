package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.components.CodeBlock
import ru.aequicor.uikit.components.TooltipGroup
import ru.aequicor.uikit.gallery.motion.*
import ru.aequicor.uikit.templates.DetailTemplate
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.chatBackdrop
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun WorkbenchScreen(
    component: ComponentSpec,
    onOpenComponent: (ComponentId) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    targetToken: Token? = null,
    onSearch: ((String) -> Unit)? = null,
    onOpenToken: (Token) -> Unit = { onOpenComponent(it.pageId) },
) {
    val window = LocalStoryboardWindow.current
    if (window == null) {
        StoryboardHost { WorkbenchScreen(component, onOpenComponent, modifier, compact, targetToken, onSearch, onOpenToken) }
        return
    }
    var selectedTab by remember(component.id) { mutableIntStateOf(0) }
    var expanded by remember(component.id) { mutableStateOf(false) }
    val page = component.page
    val isComponent = component.section == GallerySection.Components
    val isWidget = component.section == GallerySection.Composer
    var demoVersion by remember(component.id) { mutableIntStateOf(0) }
    val values = remember(component.id, demoVersion) { ExampleValues() }
    val playback = remember(component.id) { if (page.spec?.motion != null) PreviewPlayback() else null }
    val screen = remember(component.id) { androidx.compose.runtime.movableContentOf { component.content() } }
    val preview: @Composable () -> Unit = {
        CompositionLocalProvider(
            LocalPlayback provides playback,
            LocalExampleRevision provides demoVersion,
            LocalExampleValues provides values,
            LocalTargetToken provides targetToken,
            LocalOpenToken provides onOpenToken,
        ) {
            key(component.id) {
                when {
                    page.stage == Stage.Screen -> screen()
                    !isComponent && playback != null -> LiveMotion { component.content() }
                    else -> component.content()
                }
            }
        }
    }
    var restoreFocus by remember(component.id) { mutableStateOf(false) }
    val navigate by rememberUpdatedState(onOpenComponent)
    val overlay: @Composable () -> Unit = remember(component.id, window) {
        {
            StoryboardOverlay(component.title, onDismiss = {
                playback?.playing = false
                window.layer = null
                restoreFocus = true
            }) {
                val motion = requireNotNull(page.spec?.motion)
                MotionPlayer(component.id, motion.scenarios, playback = playback) {
                    Column(Modifier.fillMaxWidth()) {
                        // The workspace scrolls vertically. Give weighted content a viewport.
                        // On a phone leave room for both the editor and the frame strip.
                        if (page.stage == Stage.Screen) {
                            Box(if (compact) Modifier.heightIn(max = 404.dp) else Modifier) {
                                PreviewPanel(page.stage, preview)
                            }
                        } else preview()
                        MotionNotes(motion) {
                            playback?.playing = false
                            window.layer = null
                            navigate("motion-${component.id}")
                        }
                    }
                }
            }
        }
    }
    SideEffect { playback?.open = { window.layer = overlay } }
    val inspecting = window.layer === overlay
    DisposableEffect(overlay) {
        onDispose { if (window.layer === overlay) window.layer = null }
    }
    LaunchedEffect(restoreFocus) {
        if (restoreFocus) {
            playback?.opener?.requestFocus()
            restoreFocus = false
        }
    }
    if (expanded) {
        val spacing = Aurora.spacing
        val minimum = StateSelectorWidth + AuroraStrings.State.widestLabel() + spacing.extraSmall + spacing.medium * 2
        Column(modifier.fillMaxSize().padding(vertical = spacing.large)) {
            Box(Modifier.padding(horizontal = spacing.large)) {
                AuroraButton(AuroraStrings.BackToDocs.text, { expanded = false })
            }
            Spacer(Modifier.height(spacing.medium))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // The shell already accounts for system gesture insets.
                val inset = ((maxWidth - minimum) / 2).coerceIn(0.dp, spacing.large)
                Box(Modifier.fillMaxSize().padding(horizontal = inset)) { preview() }
            }
        }
        return
    }
    val tabs = when {
        isComponent -> emptyList()
        page.stage == Stage.Guide -> listOf(AuroraStrings.Skills, AuroraStrings.Commands)
        else -> listOf(AuroraStrings.PreviewTab, AuroraStrings.CodeTab)
    }
    val selectTab: (Int) -> Unit = { playback?.release(); selectedTab = it }
    DetailTemplate(
        tabs = tabs.map { it.text },
        tabLabelWidths = tabs.map { it.widestLabel() },
        selectedTabIndex = selectedTab,
        onTabSelected = selectTab,
        modifier = modifier,
        compact = compact,
        actions = { if (playback != null && selectedTab == 0) AnimationButton(playback) },
        footer = {
            if (!isComponent) {
                Spacer(Modifier.height(Aurora.spacing.extraExtraLarge))
                WorkbenchNeighbours(component = component, onOpenComponent = onOpenComponent)
            }
        },
    ) {
        if (inspecting) {
            Spacer(Modifier.fillMaxWidth().height(540.dp))
            return@DetailTemplate
        }
        if (selectedTab == 0 || isComponent) {
            if (page.stage == Stage.Screen) {
                AuroraButton(AuroraStrings.ExpandScreen.text, { expanded = true },
                    style = AuroraButtonStyle.Secondary)
                Spacer(Modifier.height(12.dp))
            }
            val source = component.motionSource
            when {
                page.stage == Stage.Guide -> preview()
                isComponent -> {
                    val spec = requireNotNull(page.spec)
                    val panel = PreviewPanelContent(selectedTab, selectTab) {
                        playback?.release()
                        demoVersion++
                    }
                    CompositionLocalProvider(LocalPreviewPanel provides panel) { preview() }
                    Heading(AuroraStrings.Description)
                    Text(page.description.text, Modifier.fillMaxWidth().testTag("component-description").smoothContentSize(),
                        style = Aurora.typography.bodyLarge, color = Aurora.colors.textSecondary)
                    ComponentParts(page, onOpenComponent)
                    UsageGuide(spec.usage)
                    Documentation(spec, onOpenToken, overview = true, setup = page.setup)
                }
                source != null -> {
                    Heading(AuroraStrings.Storyboard)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MotionPlayer(source.id, requireNotNull(source.page.spec?.motion).scenarios)
                    }
                }
                else -> {
                    PreviewPanel(page.stage, preview)
                    if (component.section == GallerySection.Motion) {
                        Heading(AuroraStrings.ComponentMotion)
                        GalleryCatalog.bySection(GallerySection.Motion).filter { it.motionSource != null }.forEach { entry ->
                            Text(entry.title, color = Aurora.colors.primary,
                                modifier = Modifier.fillMaxWidth().hoverAction(Aurora.shapes.small) { onOpenComponent(entry.id) }.padding(10.dp))
                        }
                    }
                    if (isWidget) {
                        Heading(AuroraStrings.Description)
                        Text(page.description.text, Modifier.fillMaxWidth().testTag("widget-description").smoothContentSize(),
                            style = Aurora.typography.bodyLarge, color = Aurora.colors.textSecondary)
                    }
                    ComponentParts(page, onOpenComponent)
                    Heading(AuroraStrings.Usage)
                    CodeBlock(component.snippet(), language = AuroraStrings.KotlinUsage.text, maxLines = 8)
                    page.spec?.let { spec ->
                        if (spec.usage.isNotEmpty()) UsageGuide(spec.usage)
                        Documentation(spec, onOpenToken, widgetName = page.codeName.takeIf { isWidget })
                    }
                }
            }
            if (page.setup && !isComponent) SetupInstructions()
            if (page.related.isNotEmpty()) {
                Heading(AuroraStrings.Related)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
                    verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
                ) {
                    page.related.forEach { id ->
                        GalleryCatalog.find(id)?.let { other ->
                            AuroraButton(other.title, { onOpenComponent(id) }, style = AuroraButtonStyle.Secondary)
                        }
                    }
                }
            }
            if (isComponent || isWidget) SearchKeywords(page, onSearch)
        } else {
            CodeBlock(code = component.snippet(), language = if (page.stage == Stage.Guide) AuroraStrings.Shell.text else AuroraStrings.Kotlin.text)
        }
    }
}

@Composable
private fun ComponentParts(page: Page, onOpen: (ComponentId) -> Unit) {
    if (page.includes.isEmpty()) return
    Heading(AuroraStrings.MadeOf)
    FlowRow(
        Modifier.fillMaxWidth().testTag("component-parts"),
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        for (id in page.includes) {
            val part = GalleryCatalog.requireById(id)
            AuroraButton(part.title, { onOpen(id) }, Modifier.testTag("part-$id"), style = AuroraButtonStyle.Secondary)
        }
    }
}

@Composable
private fun SearchKeywords(page: Page, onSearch: ((String) -> Unit)?) {
    Heading(AuroraStrings.SearchKeywords)
    val keywords = (page.searchAliases.text + " " + page.codeName.orEmpty() + " " + page.keywords)
        .split(' ').filter { it.isNotBlank() }.distinct()
    val gap = Arrangement.spacedBy(Aurora.spacing.small)
    FlowRow(Modifier.fillMaxWidth().testTag("search-keywords"), horizontalArrangement = gap, verticalArrangement = gap) {
        for (word in keywords) {
            val shape = Aurora.shapes.small
            val background = Aurora.colors.navigationHover
            val chip = if (onSearch == null) Modifier.background(background, shape)
                else Modifier.hoverAction(shape, background) { onSearch(word) }
            Text(word, chip.testTag("keyword-$word").padding(horizontal = 10.dp, vertical = 6.dp),
                color = Aurora.colors.textSecondary, style = Aurora.typography.label)
        }
    }
}

@Composable
private fun NoteTitle(title: Label) {
    Text(title.text, Modifier.padding(bottom = 6.dp),
        style = Aurora.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
}

@Composable
private fun Note(title: Label, body: Label) {
    Column(Modifier.fillMaxWidth().smoothContentSize()) {
        NoteTitle(title)
        Text(body.text, style = Aurora.typography.detail, color = Aurora.colors.textSecondary)
    }
}

@Composable
private fun MotionNotes(motion: MotionProfile, openArticle: () -> Unit) {
    Spacer(Modifier.height(Aurora.spacing.large))
    Note(AuroraStrings.Transition, motion.description)
    Text(AuroraStrings.OpenInMotion.text,
        style = Aurora.typography.label, color = Aurora.colors.primary,
        modifier = Modifier.hoverAction(Aurora.shapes.small, onClick = openArticle).padding(vertical = 10.dp))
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
        Stage.Guide -> Modifier.fillMaxWidth()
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
private fun DocumentationRows(rows: List<Pair<Label, Label>>) {
    for ((name, body) in rows) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Aurora.colors.border))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = Aurora.spacing.medium)) {
            val label = Aurora.typography.label.copy(fontWeight = FontWeight.Medium)
            if (maxWidth >= 356.dp) {
                Row {
                    Text(name.text, Modifier.width(176.dp).padding(end = Aurora.spacing.large).alignByBaseline(),
                        color = Aurora.colors.textPrimary, style = label)
                    Text(body.text, Modifier.weight(1f).alignByBaseline(),
                        color = Aurora.colors.textSecondary, style = Aurora.typography.body)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall)) {
                    Text(name.text, color = Aurora.colors.textPrimary, style = label)
                    Text(body.text, color = Aurora.colors.textSecondary, style = Aurora.typography.body)
                }
            }
        }
    }
}

@Composable
private fun Documentation(
    spec: Specification, onOpenToken: (Token) -> Unit, overview: Boolean = false,
    setup: Boolean = false, widgetName: String? = null,
) {
    Heading(AuroraStrings.Specification)
    val rows = listOfNotNull(
        AuroraStrings.Anatomy to spec.anatomy,
        AuroraStrings.Variants to spec.variants,
        AuroraStrings.States to spec.states,
        if (!overview || spec.requirements.isNotEmpty()) AuroraStrings.Behavior to spec.behavior else null,
        spec.input?.let { AuroraStrings.Input to it },
        spec.keyboard?.let { AuroraStrings.Keyboard to it },
        spec.placement?.let { AuroraStrings.Placement to it },
        AuroraStrings.Accessibility to spec.accessibility,
    )
    DocumentationRows(rows)
    if (spec.requirements.isNotEmpty()) {
        Heading(AuroraStrings.WidgetRequirements)
        Column(Modifier.fillMaxWidth().testTag("widget-requirements").smoothContentSize()) {
            for (rule in spec.requirements) key(rule.id) {
                Column(Modifier.fillMaxWidth().testTag("requirement-${rule.id}")) {
                    DocumentationRows(listOf(rule.caption to rule.expectation))
                }
            }
        }
    }
    val showProperties = overview || widgetName != null
    if (showProperties) {
        Spacer(Modifier.height(Aurora.spacing.large))
        KeyProperties(spec)
    }
    if (showProperties) spec.sizing?.let { sizing ->
        Heading(AuroraStrings.SizeAndSpacing)
        DocumentationRows(listOf(
            AuroraStrings.Width to sizing.width,
            AuroraStrings.Height to sizing.height,
            AuroraStrings.InnerPadding to sizing.padding,
            AuroraStrings.OuterMargin to sizing.margin,
        ))
    }
    if (setup) SetupInstructions()
    Heading(AuroraStrings.Tokens)
    TooltipGroup {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            spec.tokens.forEach { token -> TokenLink(token, onOpenToken) }
        }
    }
    Heading(AuroraStrings.Api)
    ApiDocumentation(spec, widgetName)
}

@Composable
private fun ApiDocumentation(spec: Specification, widgetName: String?) {
    val functions = if (widgetName == null) spec.overloads else spec.overloads + spec.parts
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val code = Aurora.typography.code
        val stacked = maxWidth < 720.dp
        val signatureWidth = if (stacked) 0.dp else {
            val measurer = rememberTextMeasurer()
            val longest = remember(spec, code, measurer) {
                val parameters = spec.api + functions.flatMap { it.parameters }
                parameters.maxOf { measurer.measure(it.signature, code, softWrap = false).size.width }
            }
            with(LocalDensity.current) { longest.toDp() }.coerceIn(maxWidth * .35f, maxWidth * .5f)
        }
        val colors = Aurora.colors
        val spacing = Aurora.spacing

        @Composable
        fun parameters(entries: List<ApiParameter>) {
            for (entry in entries) {
                val comment = "/** ${entry.description.text} */"
                val row = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
                if (stacked) {
                    Column(row.padding(vertical = spacing.small), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                        Text(entry.signature, style = code, color = colors.textSecondary)
                        Text(comment, style = code, color = colors.success)
                    }
                } else {
                    Row(row.padding(vertical = spacing.extraSmall), horizontalArrangement = Arrangement.spacedBy(spacing.large)) {
                        Text(entry.signature, Modifier.width(signatureWidth), style = code, color = colors.textSecondary)
                        Text(comment, Modifier.weight(1f), style = code, color = colors.success)
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth()) {
            if (widgetName == null) parameters(spec.api)
            else {
                Text("$widgetName(", style = code, color = colors.textPrimary)
                Column(Modifier.padding(start = spacing.large)) { parameters(spec.api) }
                Text(")", style = code, color = colors.textPrimary)
            }
            for (overload in functions) {
                Text("${overload.name}(", Modifier.padding(top = spacing.large), style = code, color = colors.textPrimary)
                Column(Modifier.padding(start = spacing.large)) { parameters(overload.parameters) }
                Text(")", style = code, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun SetupInstructions() {
    Spacer(Modifier.height(28.dp))
    Text(AuroraStrings.Setup.text, style = Aurora.typography.titleSmall, color = Aurora.colors.textPrimary)
    Spacer(Modifier.height(4.dp))
    Text(
        text = AuroraStrings.SetupDescription.text,
        style = Aurora.typography.bodyLarge,
        color = Aurora.colors.textSecondary,
    )
    Spacer(Modifier.height(12.dp))
    CodeBlock(code = "implementation(project(\":shared\"))", language = AuroraStrings.Gradle.text)
}

@Composable
private fun WorkbenchNeighbours(
    component: ComponentSpec,
    onOpenComponent: (ComponentId) -> Unit,
) {
    val pages = GalleryCatalog.displayOrder(LocalGalleryLanguage.current)
    val index = pages.indexOf(component)
    val previous = pages.getOrNull(index - 1)
    val next = pages.getOrNull(index + 1)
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
