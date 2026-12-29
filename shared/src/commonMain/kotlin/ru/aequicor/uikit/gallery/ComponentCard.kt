package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun ComponentCard(
    component: ComponentSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CatalogTile(component, onClick, modifier.wrapContentSize(Alignment.TopStart))
}

@Composable
internal fun CatalogTile(
    component: ComponentSpec,
    onClick: () -> Unit,
    modifier: Modifier,
    labelHeight: Dp? = null,
    expandedPreview: (@Composable () -> Unit)? = null,
    canvas: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val shape = Aurora.shapes.medium
    val style = Aurora.typography.titleMedium
    val title = component.page.title
    val labelWidth = if (labelHeight == null) title.widestLabel(style) else 0.dp
    val titlePadding = spacing.extraSmall + spacing.small
    Layout(
        modifier = modifier
            .testTag("catalog-tile-${component.id}")
            .clip(shape)
            .background(colors.background)
            .border(1.dp, colors.border, shape),
        content = {
            Box(
                Modifier.testTag("preview-${component.id}")
                    .previewDots(firstRow = spacing.small)
                    .then(canvas)
                    .padding(spacing.large)
                    .then(if (component.page.stage == Stage.Input) Modifier.background(colors.background) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                component.page.preview()
            }
            HorizontalDivider(thickness = 1.dp, color = colors.border)
            BoxWithConstraints(Modifier.widthIn(min = labelWidth + titlePadding * 2)) {
                val textWidth = (maxWidth - titlePadding * 2).coerceAtLeast(0.dp)
                Text(
                    text = component.title,
                    style = style,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .testTag("catalog-card-${component.id}")
                        .padding(spacing.extraSmall)
                        .componentLink(onClick)
                        .padding(spacing.small)
                        .heightIn(min = labelHeight ?: title.tallestLabel(style, textWidth)),
                )
            }
            if (expandedPreview != null) ExpandedPreviewSize(expandedPreview)
        },
    ) { children, constraints ->
        val caption = children[2].measure(constraints)
        // The canvas spans the wider of the label and the example. Box centers the live control.
        val bounds = constraints.offset(vertical = -caption.height - 1.dp.roundToPx()).copy(minWidth = caption.width)
        val expanded = children.getOrNull(3)?.measure(bounds)
        val preview = children[0].measure(bounds.copy(minHeight = expanded?.height ?: bounds.minHeight))
        val divider = children[1].measure(Constraints.fixedWidth(preview.width))
        layout(preview.width, preview.height + divider.height + caption.height) {
            preview.placeRelative(0, 0)
            divider.placeRelative(0, preview.height)
            caption.placeRelative(0, preview.height + divider.height)
        }
    }
}

// This child is measured but never placed. Dispose the samples once their maximum is known.
@Composable
private fun ExpandedPreviewSize(sample: @Composable () -> Unit) {
    val density = LocalDensity.current
    val spacing = Aurora.spacing
    BoxWithConstraints(Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }) {
        var measured by remember(sample, constraints, density, spacing, Aurora.typography) {
            mutableStateOf<Dp?>(null)
        }
        val height = measured
        if (height != null) {
            Spacer(Modifier.height(height))
        } else {
            Box(Modifier.onSizeChanged { measured = with(density) { it.height.toDp() } }.padding(spacing.large)) {
                for (language in GalleryLanguage.entries) {
                    CompositionLocalProvider(LocalGalleryLanguage provides language) { sample() }
                }
            }
        }
    }
}

@Composable
internal fun Modifier.componentLink(onClick: () -> Unit): Modifier =
    pointerHoverIcon(PointerIcon.Hand).auroraClickable(Aurora.shapes.small, onClick = onClick)
