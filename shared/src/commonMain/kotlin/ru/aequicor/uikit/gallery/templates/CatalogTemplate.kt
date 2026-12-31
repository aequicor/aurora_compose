package ru.aequicor.uikit.gallery.templates

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Compatibility entry point for clients of :shared. New consumers use the templates module. */
@Composable
fun CatalogTemplate(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    compact: Boolean = false,
    content: LazyListScope.() -> Unit,
) = ru.aequicor.uikit.templates.CatalogTemplate(
    title, description, modifier, eyebrow, compact, content,
)
