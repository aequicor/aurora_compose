package ru.aequicor.uikit.theme

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.FileFont
import java.io.File

// Use the installed macOS system face without distributing a platform font.
@OptIn(androidx.compose.ui.InternalComposeUiApi::class)
internal actual val systemFieldFont: FontFamily? by lazy {
    val file = File("/System/Library/Fonts/SFNS.ttf")
    if (!file.isFile) null else FontFamily(listOf(400, 500, 550, 600).map {
        FileFont(file, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    })
}

internal actual val webTextStyle: PlatformTextStyle? = null
