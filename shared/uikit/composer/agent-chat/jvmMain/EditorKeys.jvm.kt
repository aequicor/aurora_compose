package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable

internal actual val altBackspaceUndoes = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)

@Composable
internal actual fun ObserveDraftKeys(focused: Boolean, clipboard: DraftClipboard, onDelete: (DraftKey) -> Boolean) = Unit
