package ru.aequicor.uikit.gallery

sealed interface GalleryRoute {
    data object Catalog : GalleryRoute

    data class Component(val id: ComponentId) : GalleryRoute
}
