package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AnimatedCollapsingItems
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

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
                shape = Aurora.shapes.small,
                containerColor = Aurora.colors.textPrimary,
                contentColor = Aurora.colors.background,
            ) { Text(title, style = Aurora.typography.caption) }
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
    expandedSection: GallerySection?,
    onSectionChange: (GallerySection?) -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val current = (selectedRoute as? GalleryRoute.Component)?.let { GalleryCatalog.find(it.id) }
    var search by remember { mutableStateOf("") }
    var focusSearch by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    val scroll = rememberScrollState()
    val filtering = search.isNotBlank()
    val matches = remember(search) { GalleryCatalog.components.filter { it.matches(search) } }
    // Search is a temporary view. It never overwrites the user's disclosure state.
    val hiddenResults = remember(search) { mutableStateListOf<GallerySection>() }
    LaunchedEffect(search, rail) { scroll.scrollTo(0) }
    LaunchedEffect(rail, focusSearch) {
        if (!rail && focusSearch) {
            requester.requestFocus()
            focusSearch = false
        }
    }
    val searchTitle = Label("Поиск по каталогу", "Search catalog").text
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
                HomeRow(rail, selectedRoute == GalleryRoute.Catalog) {
                    search = ""
                    onNavigate(GalleryRoute.Catalog)
                }
                Spacer(Modifier.height(spacing.small))
            }
            if (matches.isEmpty() && !rail) {
                Text(Label("Ничего не найдено", "No results").text, style = Aurora.typography.label, color = colors.textSecondary)
                Text(Label("Сбросить поиск", "Clear search").text, color = colors.primary,
                    modifier = Modifier.hoverAction(Aurora.shapes.small) { search = "" }.padding(spacing.medium))
            }
            GallerySection.entries.forEach { section ->
                val items = (if (rail) GalleryCatalog.components else matches).filter { it.section == section }
                if (items.isNotEmpty()) key(section) {
                    RailHint(rail, section.title) {
                        AnimatedCollapsingItems(
                            title = section.title,
                            icon = section.icon,
                            items = items,
                            itemKey = { it.id },
                            itemLabel = { it.title },
                            selectedItem = current,
                            expanded = if (filtering) section !in hiddenResults else expandedSection == section,
                            onExpandedChange = { next ->
                                if (rail) {
                                    search = ""
                                    onExpand()
                                    onSectionChange(section)
                                } else if (filtering) {
                                    if (next) hiddenResults.remove(section) else hiddenResults.add(section)
                                } else onSectionChange(if (next) section else null)
                            },
                            onSelect = { onNavigate(GalleryRoute.Component(it.id)) },
                            showCount = true,
                            rail = rail,
                            modifier = Modifier.testTag("section-${section.name}"),
                        )
                    }
                }
            }
            Spacer(Modifier.height(spacing.large))
        }
    }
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
            .keyboardFocusRing(Aurora.shapes.pill)
            .semantics { selected = active }
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            Icon(AuroraIcons.Home, if (rail) name else null, Modifier.size(17.dp), tint = ink)
        }
        if (!rail) Text(name, Modifier.padding(start = 10.dp), color = ink, style = Aurora.typography.label, maxLines = 1)
    }
}
