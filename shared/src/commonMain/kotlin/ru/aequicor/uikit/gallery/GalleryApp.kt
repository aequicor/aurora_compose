package ru.aequicor.uikit.gallery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.templates.NavigationShellTemplate
import ru.aequicor.uikit.motion.PageTransition
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

@Composable
fun GalleryApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (GalleryLanguage) -> Unit,
    modifier: Modifier = Modifier,
    onPaletteChange: ((AuroraPalette) -> Unit)? = null,
) {
    var route by remember {
        mutableStateOf<GalleryRoute>(initialComponentId?.let { GalleryRoute.Component(it) } ?: GalleryRoute.Catalog())
    }
    var isDrawerOpen by remember { mutableStateOf(false) }
    val search = remember { mutableStateOf("") }
    var rail by remember { mutableStateOf(false) }
    val expanded = remember { mutableStateSetOf<String>().apply { reveal(route) } }
    fun navigate(next: GalleryRoute) {
        expanded.reveal(next)
        route = next
        isDrawerOpen = false
    }
    val openToken: (Token) -> Unit = { token -> navigate(GalleryRoute.Component(token.pageId, token)) }
    NavigationShellTemplate(
        rail = rail,
        onRailChange = { rail = it },
        isDrawerOpen = isDrawerOpen,
        onDrawerOpenChange = { isDrawerOpen = it },
        sidebar = { compact ->
            GallerySidebar(
                searchState = search,
                rail = !compact && rail,
                onExpand = { rail = false },
                expanded = expanded,
                onExpandedChange = { key, open -> if (open) expanded.add(key) else expanded.remove(key) },
                selectedRoute = route,
                onNavigate = ::navigate,
            )
        },
        topBar = { compact ->
            val current = (route as? GalleryRoute.Component)?.let { GalleryCatalog.find(it.id) }
            GalleryTopBar(
                localizedTitle = current?.toolbarTitle,
                compact = compact,
                rail = rail,
                onMenuClick = {
                    if (compact) isDrawerOpen = !isDrawerOpen else rail = !rail
                },
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onPaletteChange = onPaletteChange,
                onLanguageChange = onLanguageChange,
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { compact ->
        PageTransition(route) { currentRoute ->
            when (currentRoute) {
                is GalleryRoute.Catalog -> CompositionLocalProvider(LocalOpenToken provides openToken) {
                    CatalogScreen(
                        section = currentRoute.section,
                        group = currentRoute.group,
                        onOpenGroup = { navigate(GalleryRoute.Catalog(it.section, it)) },
                        compact = compact,
                        onOpenComponent = { navigate(GalleryRoute.Component(it)) },
                    )
                }
                is GalleryRoute.Component -> if (GalleryCatalog.find(currentRoute.id) == null) {
                    Column {
                        Text(AuroraStrings.PageNotFound.text)
                        AuroraButton(AuroraStrings.Home.text, { navigate(GalleryRoute.Catalog()) })
                    }
                } else WorkbenchScreen(
                    component = GalleryCatalog.requireById(currentRoute.id),
                    targetToken = currentRoute.token,
                    onSearch = { keyword ->
                        search.value = keyword
                        rail = false
                        if (compact) isDrawerOpen = true
                    },
                    onOpenToken = openToken,
                    compact = compact,
                    onOpenComponent = { componentId ->
                        navigate(GalleryRoute.Component(componentId))
                    },
                )
            }
        }
    }
}

// Following a link reveals its ancestors without closing any other branch.
private fun MutableSet<String>.reveal(route: GalleryRoute) {
    val page = (route as? GalleryRoute.Component)?.let { GalleryCatalog.find(it.id) }?.page
    val catalog = route as? GalleryRoute.Catalog
    val section = page?.section ?: catalog?.section ?: return
    add(section.name)
    (page?.group ?: catalog?.group)?.path?.forEach { add(it.key) }
}
