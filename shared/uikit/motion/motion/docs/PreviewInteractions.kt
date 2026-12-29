package ru.aequicor.uikit.pages.motion

import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.awaitCancellation

/** Hold the interaction explicitly selected in the button workbench. */
@Composable
internal fun previewInteractions(active: Boolean, press: Boolean): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(active, press) {
        if (!active) return@LaunchedEffect
        val enter = HoverInteraction.Enter()
        val down = if (press) PressInteraction.Press(Offset.Zero) else null
        source.emit(enter)
        try {
            if (down != null) source.emit(down)
            awaitCancellation()
        } finally {
            if (down != null) source.tryEmit(PressInteraction.Cancel(down))
            source.tryEmit(HoverInteraction.Exit(enter))
        }
    }
    return source
}
