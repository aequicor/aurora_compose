package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.aequicor.uikit.gallery.motion.StoryboardHost
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun UIKitRoot(
    modifier: Modifier = Modifier,
    preferences: GalleryPreferences = rememberGalleryPreferences(),
) {
    val settings = remember(preferences) { GallerySettings(preferences) }
    var themeMode by remember(settings) { mutableStateOf(settings.theme()) }
    var palette by remember(settings) { mutableStateOf(settings.palette()) }
    var language by remember(settings) { mutableStateOf(settings.language()) }
    CompositionLocalProvider(LocalGalleryLanguage provides language) {
        AuroraTheme(themeMode = themeMode, palette = palette) {
            val background = Aurora.colors.background
            LaunchedEffect(language, background) { updateGalleryDocument(language.code, background) }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(background)
                    .safeContentPadding(),
            ) {
                StoryboardHost(preferences) {
                    GalleryApp(
                        themeMode = themeMode,
                        onPaletteChange = {
                            palette = it
                            settings.savePalette(it)
                        },
                        onThemeModeChange = {
                            themeMode = it
                            settings.saveTheme(it)
                        },
                        onLanguageChange = {
                            language = it
                            settings.saveLanguage(it)
                        },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun UIKitRootPreview() {
    UIKitRoot()
}
