package ru.aequicor.uikit.pages.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.CodeBlock
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TemplatesDemo
import ru.aequicor.uikit.gallery.templates.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    section = GallerySection.Composer,
    stage = Stage.Screen,
    codeName = "CatalogTemplate",
    title = S.Templates,
    keywords = "CatalogTemplate DetailTemplate NavigationShellTemplate",
    searchAliases = S.TemplatesKeywords,
    description = S.TemplateIntro,
    content = { TemplateExamples() },
    preview = { TemplatesDemo() },
    snippet = { templateCode(0) },
    related = listOf("card", "reader-screen", "button"),
    spec = Specification(
        anatomy = S.TemplateAnatomy,
        variants = S.TemplateVariants,
        states = S.TemplateStates,
        behavior = S.TemplateBehavior,
        keyboard = S.TemplateKeyboard,
        accessibility = S.TemplateAccessibility,
        sizing = ComponentSizing(S.TemplateWidth, S.TemplateHeight, S.TemplatePadding),
        requirements = listOf(
            WidgetRequirement("LAY-01", S.TemplateNavigation, S.TemplateResizeCheck),
            WidgetRequirement("LAY-02", S.Detail, S.TemplateTabCheck),
        ),
        tokens = listOf(Token.Text, Token.Secondary, Token.Body, Token.Padding, Token.Gap),
        api = listOf(
            ApiParameter("title: String", S.TemplateTitle),
            ApiParameter("description: String", S.TemplateDescription),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
            ApiParameter("eyebrow: String? = null", S.TemplateEyebrow),
            ApiParameter("compact: Boolean = false", S.TemplateCompact),
            ApiParameter("content: LazyListScope.() → Unit", S.TemplateItems),
        ),
        parts = listOf(
            ApiOverload("DetailTemplate", listOf(
                ApiParameter("tabs: List<String>", S.TemplateTabs),
                ApiParameter("selectedTabIndex: Int", S.TemplateTabIndex),
                ApiParameter("onTabSelected: (Int) → Unit", S.TemplateSelect),
                ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
                ApiParameter("compact: Boolean = false", S.TemplateCompact),
                ApiParameter("actions: @Composable () → Unit = {}", S.TemplateActions),
                ApiParameter("footer: @Composable ColumnScope.() → Unit = {}", S.TemplateFooter),
                ApiParameter("tabLabelWidths: List<Dp> = emptyList()", S.TemplateTabWidths),
                ApiParameter("content: @Composable ColumnScope.() → Unit", S.TemplateContent),
            )),
            ApiOverload("NavigationShellTemplate", listOf(
                ApiParameter("isDrawerOpen: Boolean", S.TemplateOpen),
                ApiParameter("onDrawerOpenChange: (Boolean) → Unit", S.TemplateDrawerChange),
                ApiParameter("sidebar: @Composable (compact: Boolean) → Unit", S.TemplateSidebar),
                ApiParameter("topBar: @Composable (compact: Boolean) → Unit", S.TemplateTopBar),
                ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
                ApiParameter("rail: Boolean = false", S.TemplateRail),
                ApiParameter("onRailChange: (Boolean) → Unit = {}", S.TemplateRailChange),
                ApiParameter("content: @Composable (compact: Boolean) → Unit", S.TemplateMain),
            )),
        ),
    ),
)

@Composable
private fun TemplateExamples() {
    var mode by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(0) }
    var drawer by remember { mutableStateOf(false) }
    var rail by remember { mutableStateOf(false) }
    fun show(index: Int) {
        drawer = false
        mode = index
    }
    StatePreview(
        mode, listOf(0 to S.Catalog, 1 to S.Detail, 2 to S.TemplateNavigation), ::show,
        properties = {}, code = { templateCode(mode) }, screen = true,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().testTag("template-example-$mode")) {
            val narrow = maxWidth < 768.dp
            when (mode) {
                0 -> CatalogTemplate(S.Catalog.text, S.TemplateIntro.text, compact = narrow) {
                    item { AuroraButton(S.Detail.text, { show(1) }, Modifier.testTag("template-details")) }
                    item { AuroraButton(S.TemplateNavigation.text, { show(2) }, Modifier.testTag("template-shell")) }
                }
                1 -> DetailTemplate(listOf(S.PreviewTab.text, S.CodeTab.text), selected, { selected = it }, compact = narrow) {
                    if (selected == 0) TemplatesDemo(Modifier.fillMaxWidth())
                    else CodeBlock(templateCode(1), language = S.Kotlin.text)
                    Spacer(Modifier.height(Aurora.spacing.large))
                    AuroraButton(S.Catalog.text, { show(0) }, Modifier.testTag("template-return"))
                }
                else -> NavigationShellTemplate(
                    isDrawerOpen = drawer, onDrawerOpenChange = { drawer = it },
                    sidebar = { compact ->
                        Column(
                            Modifier.width(if (compact) 232.dp else Aurora.spacing.sidebarWidth)
                                .fillMaxHeight().background(Aurora.colors.surface)
                                .padding(Aurora.spacing.small),
                        ) {
                            if (compact || !rail) AuroraButton(S.Catalog.text, { show(0) })
                            else AuroraIconButton(AuroraIcons.GridView, S.Catalog.text, { show(0) })
                        }
                    },
                    topBar = { compact ->
                        Row(Modifier.fillMaxWidth().padding(Aurora.spacing.small)) {
                            AuroraButton(if (compact) S.OpenMenu.text else S.TemplateNavigation.text,
                                { if (compact) drawer = !drawer else rail = !rail }, Modifier.testTag("template-nav-toggle"))
                        }
                    },
                    rail = rail, onRailChange = { rail = it },
                ) {
                    Column(Modifier.padding(Aurora.spacing.medium)) {
                        Text(S.TemplateResizeCheck.text, style = Aurora.typography.body)
                    }
                }
            }
        }
    }
}

@Composable
private fun templateCode(mode: Int): String = when (mode) {
    0 -> """
        CatalogTemplate(
            title = "${S.Catalog.text}",
            description = "${S.TemplateIntro.text}",
        ) {
            item { AuroraButton("${S.Detail.text}", onOpenDetail) }
            item { AuroraButton("${S.TemplateNavigation.text}", onOpenNavigation) }
        }
    """
    1 -> """
        var selected by remember { mutableIntStateOf(0) }
        DetailTemplate(
            tabs = listOf("${S.PreviewTab.text}", "${S.CodeTab.text}"),
            selectedTabIndex = selected,
            onTabSelected = { selected = it },
        ) {
            if (selected == 0) preview() else code()
        }
    """
    else -> """
        var drawer by remember { mutableStateOf(false) }
        var rail by remember { mutableStateOf(false) }
        NavigationShellTemplate(
            isDrawerOpen = drawer,
            onDrawerOpenChange = { drawer = it },
            sidebar = { compact -> sidebar(compact) },
            topBar = { compact -> toolbar(compact) },
            rail = rail,
            onRailChange = { rail = it },
        ) { compact -> content(compact) }
    """
}.trimIndent()
