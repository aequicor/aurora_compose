package ru.aequicor.uikit.pages.pagination

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.AuroraPagination
import ru.aequicor.uikit.gallery.forCode

@Composable
internal fun PaginationExample() {
    var page by remember { mutableStateOf(3) }.forCode("page")
    AuroraPagination(page, 24, { page = it })
}

@Composable
internal fun PaginationAlternativeExample() {
    var page by remember { mutableStateOf(3) }.forCode("page")
    AuroraPagination(page, 3, { page = it })
}
