package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.*

/** Key commands do not depend on a native event's lifetime or platform representation. */
internal data class DraftKey(
    val key: Key,
    val isAltPressed: Boolean = false,
    val isCtrlPressed: Boolean = false,
    val isMetaPressed: Boolean = false,
    val isShiftPressed: Boolean = false,
) {
    constructor(event: KeyEvent) : this(
        event.key, event.isAltPressed, event.isCtrlPressed, event.isMetaPressed, event.isShiftPressed,
    )
}

internal expect val altBackspaceUndoes: Boolean

@Composable
internal expect fun ObserveDraftKeys(focused: Boolean, clipboard: DraftClipboard, onDelete: (DraftKey) -> Boolean)
