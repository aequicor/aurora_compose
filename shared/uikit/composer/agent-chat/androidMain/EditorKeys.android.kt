package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable

internal actual val altBackspaceUndoes = false

@Composable
internal actual fun ObserveDraftKeys(focused: Boolean, clipboard: DraftClipboard, onDelete: (DraftKey) -> Boolean) = Unit
