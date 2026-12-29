package ru.aequicor.uikit.components.dropdown

import androidx.compose.ui.window.PopupProperties

internal actual fun dropdownMenuPopupProperties(
    focusable: Boolean,
    dismissOnClickOutside: Boolean,
): PopupProperties = PopupProperties(
    focusable = focusable,
    dismissOnBackPress = false,
    dismissOnClickOutside = dismissOnClickOutside,
    clippingEnabled = false,
    usePlatformDefaultWidth = false,
)
