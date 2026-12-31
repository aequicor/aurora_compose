package ru.aequicor.uikit.components.dropdown

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.PopupProperties

@OptIn(ExperimentalComposeUiApi::class)
@AuroraInternalApi
actual fun dropdownMenuPopupProperties(
    focusable: Boolean,
    dismissOnClickOutside: Boolean,
): PopupProperties = PopupProperties(
    focusable = focusable,
    dismissOnBackPress = false,
    dismissOnClickOutside = dismissOnClickOutside,
    clippingEnabled = false,
    usePlatformDefaultWidth = false,
    usePlatformInsets = true,
    consumePointerInputOutside = false,
)
