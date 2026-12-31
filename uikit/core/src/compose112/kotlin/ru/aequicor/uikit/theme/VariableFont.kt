package ru.aequicor.uikit.theme

import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import java.io.File

// The variable font factory changed in Compose 1.13. Keep the same font axes.
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
internal fun variableFileFont(file: File, weight: FontWeight) =
    Font(file, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
