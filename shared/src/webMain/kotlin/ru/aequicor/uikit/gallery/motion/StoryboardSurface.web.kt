package ru.aequicor.uikit.gallery.motion

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun StoryboardSurface(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) = content()

internal actual fun Modifier.horizontalResizeCursor(): Modifier = this
