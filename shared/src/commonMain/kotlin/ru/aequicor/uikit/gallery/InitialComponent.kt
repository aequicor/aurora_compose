package ru.aequicor.uikit.gallery

internal fun latestComponent(entries: List<ComponentSpec>): ComponentSpec? =
    entries.filter { it.section == GallerySection.Components }
        .maxWithOrNull(compareBy({ it.page.addedAt }, { it.id }))

val initialComponentId: ComponentId? = latestComponent(GalleryCatalog.components)?.id
