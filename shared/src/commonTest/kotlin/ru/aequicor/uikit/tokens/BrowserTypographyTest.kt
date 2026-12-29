package ru.aequicor.uikit.tokens

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class BrowserTypographyTest {
    @Test
    fun readingAndCodeUseLargerStylesWithoutResizingMenuRows() {
        val desktop = AuroraTypography.heartbeat(FontFamily.SansSerif, touch = false)
        // A distinct stand-in makes a fallback to the generic Monospace family detectable.
        val suppliedFont = FontFamily.Serif
        val web = AuroraTypography.browser(FontFamily.SansSerif, suppliedFont, symbols = FontFamily.Default)

        for (style in listOf(web.body, web.bodyLarge, web.detail)) {
            assertEquals(16.sp, style.fontSize)
            assertEquals(24.sp, style.lineHeight)
        }
        assertEquals(suppliedFont, web.code.fontFamily)
        assertEquals(FontFamily.Default, web.shortcutSymbols)
        assertEquals(14.sp, web.code.fontSize)
        assertEquals(22.sp, web.code.lineHeight)
        assertEquals(desktop.label, web.label)
        assertEquals(desktop.caption, web.caption)
    }
}
