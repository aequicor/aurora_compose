package ru.aequicor.uikit.gallery

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.gallery.templates.NavigationShellTemplate
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.toMillisInt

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
    val motion = Aurora.motion
    NavigationShellTemplate(
        isDrawerOpen = isDrawerOpen,
        onDrawerOpenChange = { isDrawerOpen = it },
        sidebar = {
            GallerySidebar(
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
                onMenuClick = { isDrawerOpen = !isDrawerOpen },
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onLanguageChange = onLanguageChange,
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { compact ->
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                (fadeIn(tween(motion.normal.toMillisInt())) +
                    slideInVertically(
                        animationSpec = tween(motion.normal.toMillisInt(), easing = motion.enterEasing),
                    ) { fullHeight -> fullHeight / 24 }) togetherWith
                    fadeOut(tween(motion.fast.toMillisInt()))
            },
            label = "galleryRoute",
        ) { currentRoute ->
            when (currentRoute) {
                GalleryRoute.Catalog -> CatalogScreen(
                    compact = compact,
                    onOpenComponent = { componentId ->
                        route = GalleryRoute.Component(componentId)
                    },
                )
                is GalleryRoute.Component -> WorkbenchScreen(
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
