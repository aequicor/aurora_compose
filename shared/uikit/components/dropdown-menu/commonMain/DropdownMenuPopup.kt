package ru.aequicor.uikit.components.dropdown

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.ui.window.PopupProperties

/**
 * Popup properties for menu panels.
 *
 * On Skiko platforms the popup never consumes pointer input outside its own bounds
 * (`consumePointerInputOutside = false`) so outside presses pass through to the control under the
 * pointer, matching the reference's pass-through dismissal. Platforms without that knob fall back
 * to the common Popup behaviour.
 */
@AuroraInternalApi
expect fun dropdownMenuPopupProperties(
    focusable: Boolean,
    dismissOnClickOutside: Boolean,
): PopupProperties
