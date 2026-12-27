package ru.aequicor.uikit.components.dropdown

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Typeface
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle

internal actual val dropdownShortcutSymbolFont: FontFamily? by lazy {
    // Chrome on Windows uses this system face for Shift and Command.
    FontMgr.default.matchFamilyStyle("Cambria Math", FontStyle.NORMAL)
        ?.takeIf { it.familyName == "Cambria Math" }
        ?.let { FontFamily(Typeface(it)) }
}
