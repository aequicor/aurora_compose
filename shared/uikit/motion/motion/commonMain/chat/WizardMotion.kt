package ru.aequicor.uikit.motion

import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

/** Avoid flashing progress for the usual short settings update. */
@Composable
internal fun Modifier.wizardLoading(color: Color): Modifier {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(400); ready = true }
    return if (ready) streamShimmer(color.copy(alpha = .25f), color)
        .background(color.copy(alpha = .25f)) else this
}
