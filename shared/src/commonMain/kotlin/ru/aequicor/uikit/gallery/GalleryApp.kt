package ru.aequicor.uikit.gallery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.templates.NavigationShellTemplate
import ru.aequicor.uikit.motion.PageTransition
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

@Composable
fun GalleryApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (GalleryLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var route by remember {
        mutableStateOf<GalleryRoute>(GalleryRoute.Component(initialComponentId))
    }
    var isDrawerOpen by remember { mutableStateOf(false) }
    var rail by remember { mutableStateOf(false) }
    var expandedSection by remember(route) {
        val id = (route as? GalleryRoute.Component)?.id
        mutableStateOf(id?.let { GalleryCatalog.find(it)?.section })
    }
    NavigationShellTemplate(
        rail = rail,
        onRailChange = { rail = it },
        isDrawerOpen = isDrawerOpen,
        onDrawerOpenChange = { isDrawerOpen = it },
        sidebar = { compact ->
            GallerySidebar(
                rail = !compact && rail,
                onExpand = { rail = false },
                expandedSection = expandedSection,
                onSectionChange = { expandedSection = it },
                selectedRoute = route,
                onNavigate = { nextRoute ->
                    route = nextRoute
                    isDrawerOpen = false
                },
            )
        },
        topBar = { compact ->
            GalleryTopBar(
                compact = compact,
                rail = rail,
                onMenuClick = {
                    if (compact) isDrawerOpen = !isDrawerOpen else rail = !rail
                },
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onLanguageChange = onLanguageChange,
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { compact ->
        PageTransition(route) { currentRoute ->
            when (currentRoute) {
                GalleryRoute.Catalog -> CatalogScreen(
                    compact = compact,
                    onOpenComponent = { componentId ->
                        route = GalleryRoute.Component(componentId)
                    },
                )
                is GalleryRoute.Component -> if (GalleryCatalog.find(currentRoute.id) == null) {
                    Column {
                        Text(Label("Страница не найдена", "Page not found").text)
                        AuroraButton(AuroraStrings.Home.text, { route = GalleryRoute.Catalog })
                    }
                } else WorkbenchScreen(
                    component = GalleryCatalog.requireById(currentRoute.id),
                    compact = compact,
                    onOpenComponent = { componentId ->
                        route = GalleryRoute.Component(componentId)
                    },
                )
            }
        }
    }
}
