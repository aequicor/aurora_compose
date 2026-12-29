package ru.aequicor.uikit.gallery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.gallery.templates.CatalogTemplate
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun CatalogScreen(
    onOpenComponent: (ComponentId) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    section: GallerySection? = null,
    group: GalleryGroup? = null,
    onOpenGroup: ((GalleryGroup) -> Unit)? = null,
) {
    val language = LocalGalleryLanguage.current
    val groups = remember(language, section, group) {
        val entries = GalleryCatalog.displayOrder(language).filter {
            when {
                group != null -> group in it.page.group?.path.orEmpty()
                section != null -> it.section == section
                else -> true
            }
        }
        val depth = group?.path?.size ?: 0
        val byGroup = entries.groupBy { if (section == null && group == null) null else it.page.group?.path?.getOrNull(depth) }
        if (section?.alphabetical == true && byGroup.size > 1) {
            val titles = titleComparator(language.code)
            byGroup.entries.sortedWith(compareBy(titles) { it.key?.title?.resolve(language).orEmpty() })
        } else byGroup.entries.toList()
    }
    val path = group?.let {
        (listOf(it.section.nameLabel) + it.path.dropLast(1).map { ancestor -> ancestor.title })
            .joinToString("  /  ") { label -> label.resolve(language) }
    }
    CatalogTemplate(
        title = group?.title?.text ?: section?.title ?: AuroraStrings.CatalogTitle.text,
        description = path ?: section?.summary?.text ?: AuroraStrings.CatalogDescription.text,
        eyebrow = if (section == null && group == null) AuroraStrings.AllComponents.text else null,
        modifier = modifier.testTag("catalog-${group?.key ?: section?.name ?: "all"}"),
        compact = compact,
    ) {
        if (group == textFields) {
            item(key = "field-showcase") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    TextFieldsShowcase(onOpenComponent = onOpenComponent)
                }
            }
        }
        for ((branch, pages) in groups) {
            if (branch != null) {
                item(key = branch.key) {
                    val link = if (onOpenGroup == null) Modifier else Modifier
                        .hoverAction(Aurora.shapes.small) { onOpenGroup(branch) }
                        .padding(vertical = Aurora.spacing.extraSmall)
                    Row(Modifier.semantics { heading() }.then(link), verticalAlignment = Alignment.CenterVertically) {
                        Text(branch.title.text, style = Aurora.typography.titleLarge, color = Aurora.colors.textPrimary)
                        if (onOpenGroup != null) {
                            Icon(AuroraIcons.ChevronRight, null, Modifier.size(20.dp), tint = Aurora.colors.textSecondary)
                        }
                    }
                }
            }
            item(key = "cards-${branch?.key ?: "root"}") {
                CatalogCards(pages, onOpenComponent)
            }
        }
    }
}

private data class CatalogCell(val width: Dp, val labelHeight: Dp, val row: List<ComponentSpec>)

@Composable
internal fun CatalogCards(components: List<ComponentSpec>, onOpenComponent: (ComponentId) -> Unit) {
    if (components.isEmpty()) return
    val space = Aurora.spacing
    val gap = Arrangement.spacedBy(space.large)
    val compact = components.all { it.section == GallerySection.Components && it.page.stage != Stage.Input }
    val minWidth = if (compact) 216.dp else 272.dp
    val heights = remember(components) { components.associate { it.id to mutableIntStateOf(0) } }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val available = constraints.maxWidth
        val gapPx = with(density) { space.large.roundToPx() }
        val columns = with(density) { (available + gapPx) / (minWidth.roundToPx() + gapPx) }.coerceAtLeast(1)
        val rows = (components.size + columns - 1) / columns
        val style = Aurora.typography.titleMedium
        val titlePadding = (space.extraSmall + space.small) * 2
        val cells = ArrayList<CatalogCell>(components.size)
        for (row in 0 until rows) {
            // Spread the remainder across rows, e.g. seven cards in three rows become 3 + 2 + 2.
            val count = components.size / rows + if (row < components.size % rows) 1 else 0
            val entries = components.subList(cells.size, cells.size + count)
            val usable = available - gapPx * (count - 1)
            // Cap small standalone groups, but keep the edges of balanced rows aligned.
            val limit = when {
                count == 1 -> 360.dp
                rows == 1 -> minWidth * 2
                else -> Dp.Infinity
            }
            val width = with(density) { (usable / count).toDp() }.coerceAtMost(limit)
            val textWidth = (width - titlePadding).coerceAtLeast(0.dp)
            val labelHeight = entries.maxOf { it.page.title.tallestLabel(style, textWidth) }
            repeat(count) { index ->
                val extra = if (index < usable % count) 1 else 0
                val cellWidth = with(density) { (usable / count + extra).toDp() }.coerceAtMost(limit)
                cells.add(CatalogCell(cellWidth, labelHeight, entries))
            }
        }

        // Keep the keyed children in one loop so moving to another row preserves edits and focus.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = gap, verticalArrangement = gap) {
            components.forEachIndexed { index, component ->
                key(component.id) {
                    val cell = cells[index]
                    CatalogTile(
                        component = component,
                        onClick = { onOpenComponent(component.id) },
                        modifier = Modifier.width(cell.width),
                        labelHeight = cell.labelHeight,
                        expandedPreview = component.page.expandedPreview,
                        // Share natural heights during layout, without recomposing controls on each frame.
                        canvas = Modifier.layout { measurable, bounds ->
                            val content = measurable.measure(bounds)
                            heights.getValue(component.id).intValue = content.height
                            val tallest = cell.row.maxOf { heights.getValue(it.id).intValue }
                            val height = bounds.constrainHeight(maxOf(96.dp.roundToPx(), tallest))
                            layout(content.width, height) {
                                content.placeRelative(0, (height - content.height) / 2)
                            }
                        },
                    )
                }
            }
        }
    }
}

private val GallerySection.summary: Label
    get() = when (this) {
        GallerySection.Design -> AuroraStrings.DesignSummary
        GallerySection.Motion -> AuroraStrings.MotionSummary
        GallerySection.Effects -> AuroraStrings.EffectsSummary
        GallerySection.Components -> AuroraStrings.ComponentsSummary
        GallerySection.Icons -> AuroraStrings.IconsSummary
        GallerySection.Illustration -> AuroraStrings.IllustrationSummary
        GallerySection.Composer -> AuroraStrings.ComposerSummary
    }
