package ru.aequicor.uikit.gallery

sealed interface GalleryRoute {
    data class Catalog(val section: GallerySection? = null, val group: GalleryGroup? = null) : GalleryRoute {
        init { require(group == null || group.section == section) }
    }

    data class Component(val id: ComponentId, val token: Token? = null) : GalleryRoute
}
