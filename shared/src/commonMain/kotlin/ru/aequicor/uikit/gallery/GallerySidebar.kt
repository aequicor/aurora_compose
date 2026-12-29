package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.CollapsingBranch
import ru.aequicor.uikit.components.CollapsingItem
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.popupMask
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

internal val GallerySection.icon
    get() = when (this) {
        GallerySection.Design -> AuroraIcons.Palette
        GallerySection.Motion -> AuroraIcons.Play
        GallerySection.Effects -> AuroraIcons.Sparkles
        GallerySection.Components -> AuroraIcons.Widgets
        GallerySection.Icons -> AuroraIcons.Star
        GallerySection.Illustration -> AuroraIcons.Image
        GallerySection.Composer -> AuroraIcons.GridView
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RailHint(rail: Boolean, title: String, content: @Composable () -> Unit) {
    val state = rememberTooltipState()
    LaunchedEffect(rail) { if (!rail) state.dismiss() }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
        tooltip = {
            PlainTooltip(
                modifier = Modifier.popupMask(Aurora.shapes.small),
                shape = Aurora.shapes.small,
                containerColor = Aurora.colors.textPrimary,
                contentColor = Aurora.colors.background,
            ) { androidx.compose.material3.Text(title, style = Aurora.typography.caption) }
        },
        state = state,
        enableUserInput = rail,
        content = content,
    )
}

@Composable
fun GallerySidebar(
    selectedRoute: GalleryRoute,
    onNavigate: (GalleryRoute) -> Unit,
    modifier: Modifier = Modifier,
    rail: Boolean = false,
    onExpand: () -> Unit = {},
    expanded: Set<String>,
    onExpandedChange: (String, Boolean) -> Unit,
    searchState: MutableState<String> = remember { mutableStateOf("") },
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val current = (selectedRoute as? GalleryRoute.Component)?.let { GalleryCatalog.find(it.id) }
    var search by searchState
    var focusSearch by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    val scroll = rememberScrollState()
    val filtering = search.isNotBlank()
    val language = LocalGalleryLanguage.current
    val matches = remember(search, language) { GalleryCatalog.search(search, language) }
    // Search is a temporary view. It never overwrites the user's disclosure state.
    val hiddenResults = remember(search, language) { mutableStateSetOf<String>() }
    val selectedPath = (current?.page?.group ?: (selectedRoute as? GalleryRoute.Catalog)?.group)?.path.orEmpty()
    fun isOpen(key: String) = if (filtering) key !in hiddenResults else key in expanded
    fun toggle(key: String, open: Boolean) {
        if (filtering) {
            if (open) hiddenResults.remove(key) else hiddenResults.add(key)
        } else onExpandedChange(key, open)
    }

    @Composable
    fun SidebarItem(item: CatalogItem, itemModifier: Modifier, enabled: Boolean) {
        when (item) {
            is CatalogItem.Leaf -> CollapsingItem(
                label = item.entry.title,
                selected = item.entry == current,
                enabled = enabled,
                reduced = false,
                modifier = if (enabled && !filtering && item.entry == current)
                    itemModifier.revealSelectedPage() else itemModifier,
                onClick = { onNavigate(GalleryRoute.Component(item.entry.id)) },
            )
            is CatalogItem.Branch -> {
                val group = item.group
                val route = GalleryRoute.Catalog(group.section, group)
                val selected = selectedRoute == route
                val open = isOpen(group.key)
                CollapsingBranch(
                    title = group.title.text,
                    icon = null,
                    items = item.children,
                    itemKey = { it.key },
                    modifier = itemModifier.testTag("group-${group.key}"),
                    expanded = open,
                    onExpandedChange = { toggle(group.key, it) },
                    active = selected || (!open && group in selectedPath),
                    count = item.entries.size,
                    groupSelected = selected,
                    parentOpen = enabled,
                    onGroupClick = {
                        search = ""
                        onNavigate(route)
                    },
                ) { child, childModifier, childEnabled -> SidebarItem(child, childModifier, childEnabled) }
            }
        }
    }
    LaunchedEffect(search, language, rail) { scroll.scrollTo(0) }
    LaunchedEffect(rail, focusSearch) {
        if (!rail && focusSearch) {
            requester.requestFocus()
            focusSearch = false
        }
    }
    val searchTitle = AuroraStrings.SearchCatalog.text
    Column(
        modifier.fillMaxHeight().width(spacing.sidebarWidth).background(colors.background)
            .clipToBounds().padding(horizontal = spacing.medium).padding(top = spacing.large),
    ) {
        if (rail) {
            Box(Modifier.size(44.dp, 42.dp), contentAlignment = Alignment.Center) {
                AuroraIconButton(AuroraIcons.Search, searchTitle, {
                    focusSearch = true
                    onExpand()
                })
            }
        } else {
            Search(search, { search = it }, searchTitle, "catalog-search", Modifier.focusRequester(requester))
        }
        Spacer(Modifier.height(spacing.medium))
        Column(Modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(spacing.tiny)) {
            if (!filtering || rail) {
                HomeRow(rail, selectedRoute == GalleryRoute.Catalog()) {
                    search = ""
                    onNavigate(GalleryRoute.Catalog())
                }
                Spacer(Modifier.height(spacing.small))
            }
            if (matches.isEmpty() && !rail) {
                Text(AuroraStrings.NoResults.text, style = Aurora.typography.label, color = colors.textSecondary)
                Text(AuroraStrings.ClearSearch.text, color = colors.primary,
                    modifier = Modifier.hoverAction(Aurora.shapes.small) { search = "" }.padding(spacing.medium))
            }
            GallerySection.entries.forEach { section ->
                val items = (if (rail) GalleryCatalog.components else matches).filter { it.section == section }
                if (items.isNotEmpty()) key(section, filtering) {
                    RailHint(rail, section.title) {
                        val selected = selectedRoute == GalleryRoute.Catalog(section)
                        val sectionModifier = Modifier.testTag("section-${section.name}")
                        CollapsingBranch(
                            title = section.title,
                            icon = section.icon,
                            items = remember(items, language) { catalogItems(items, language) },
                            itemKey = { it.key },
                            active = current?.section == section || (selectedRoute as? GalleryRoute.Catalog)?.section == section,
                            groupSelected = selected,
                            onGroupClick = {
                                if (rail) onExpand()
                                if (filtering) search = ""
                                onNavigate(GalleryRoute.Catalog(section))
                            },
                            expanded = isOpen(section.name),
                            onExpandedChange = { next ->
                                if (rail) {
                                    search = ""
                                    onExpand()
                                    onExpandedChange(section.name, true)
                                } else toggle(section.name, next)
                            },
                            count = items.size,
                            rail = rail,
                            modifier = if (selected && !rail && !filtering && isOpen(section.name))
                                sectionModifier.revealSelectedPage() else sectionModifier,
                        ) { item, itemModifier, enabled -> SidebarItem(item, itemModifier, enabled) }
                    }
                }
            }
            Spacer(Modifier.height(spacing.large))
        }
    }
}

// Reveal a deep selection or the first rows of a newly opened section without taking focus.
@Composable
private fun Modifier.revealSelectedPage(): Modifier {
    val target = remember { BringIntoViewRequester() }
    val margin = with(LocalDensity.current) { Aurora.spacing.large.toPx() }
    val preview = with(LocalDensity.current) { 112.dp.toPx() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(size, LocalGalleryLanguage.current) {
        if (size != IntSize.Zero) {
            val bottom = minOf(size.height.toFloat(), preview)
            target.bringIntoView(Rect(0f, -margin, size.width.toFloat(), bottom + margin))
        }
    }
    return onSizeChanged { size = it }.bringIntoViewRequester(target)
}

@Composable
private fun HomeRow(rail: Boolean, active: Boolean, onClick: () -> Unit) {
    val colors = Aurora.colors
    val interactions = remember { MutableInteractionSource() }
    val name = AuroraStrings.Home.text
    val ink = if (active) colors.primary else colors.textSecondary
    Row(
        Modifier.fillMaxWidth().height(36.dp)
            .hoverEffect(Aurora.shapes.pill, interactions,
                if (active) colors.navigationSelected else colors.background,
                if (active) colors.navigationSelectedHover else colors.navigationHover)
            .semantics { selected = active }
            .auroraClickable(Aurora.shapes.pill, interactions, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            Icon(AuroraIcons.Home, if (rail) name else null, Modifier.size(17.dp), tint = ink)
        }
        if (!rail) Text(name, Modifier.padding(start = 10.dp), color = ink, style = Aurora.typography.label, maxLines = 1)
    }
}
