package ru.aequicor.uikit.theme

import androidx.compose.runtime.Composable

@Composable
internal actual fun platformFonts(dark: Boolean): PlatformFonts = nativeFonts()
