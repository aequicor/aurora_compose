package ru.aequicor.uikit.gallery

import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.gallery.templates.CatalogTemplate
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun CatalogScreen(
    onOpenComponent: (ComponentId) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    CatalogTemplate(
        title = AuroraStrings.CatalogTitle.text,
        description = AuroraStrings.CatalogDescription.text,
        eyebrow = AuroraStrings.AllComponents.text,
        modifier = modifier,
        compact = compact,
    ) {
        items(GalleryCatalog.components, key = { it.id }) { component ->
            ComponentCard(
                component = component,
                onClick = { onOpenComponent(component.id) },
            )
        }
    }
}
