package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

@Composable
fun UIKitRoot(modifier: Modifier = Modifier) {
    var themeMode by remember { mutableStateOf(ThemeMode.Dark) }
    AuroraTheme(themeMode = themeMode) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Aurora.colors.background)
                .safeContentPadding(),
        ) {
            GalleryApp(
                themeMode = themeMode,
                onThemeModeChange = { themeMode = it },
            )
        }
    }
}

@Preview
@Composable
private fun UIKitRootPreview() {
    UIKitRoot()
}
