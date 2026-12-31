package ru.aequicor.uikit.theme

import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.FileFont
import java.io.File

// The variable font factory changed in Compose 1.13. Keep the same font axes.
@OptIn(androidx.compose.ui.InternalComposeUiApi::class)
internal fun variableFileFont(file: File, weight: FontWeight) =
    FileFont(file, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
