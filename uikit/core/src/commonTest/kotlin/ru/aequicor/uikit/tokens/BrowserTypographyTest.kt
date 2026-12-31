package ru.aequicor.uikit.tokens

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class BrowserTypographyTest {
    @Test
    fun browserUsesSuppliedFontsAndSeparatesButtonsFromCompactControls() {
        // Distinct stand-ins make a fallback to generic Monospace detectable.
        val web = AuroraTypography.browser(inter = FontFamily.SansSerif, mono = FontFamily.Serif)

        assertEquals(FontFamily.SansSerif, web.bodyLarge.fontFamily)
        assertEquals(19.sp, web.bodyLarge.fontSize)
        assertEquals(30.sp, web.bodyLarge.lineHeight)
        assertEquals(FontWeight.Normal, web.bodyLarge.fontWeight)
        for (style in listOf(web.body, web.detail)) {
            assertEquals(FontFamily.SansSerif, style.fontFamily)
            assertEquals(16.sp, style.fontSize)
            assertEquals(24.sp, style.lineHeight)
        }
        assertEquals(FontFamily.SansSerif, web.shortcutSymbols)
        assertEquals(FontFamily.Serif, web.code.fontFamily)
        assertEquals(16.sp, web.code.fontSize)
        assertEquals(24.sp, web.code.lineHeight)
        assertEquals(FontWeight.Medium, web.code.fontWeight)
        assertEquals(14.sp, web.label.fontSize)
        assertEquals(20.sp, web.label.lineHeight)
        assertEquals(16.sp, web.buttonLabel.fontSize)
        assertEquals(FontWeight.Medium, web.buttonLabel.fontWeight)
    }

    @Test
    fun nativeButtonsKeepTheirOriginalLabelStyle() {
        for (touch in listOf(true, false)) {
            val native = AuroraTypography.heartbeat(FontFamily.SansSerif, touch)
            assertEquals(native.label, native.buttonLabel)
        }
    }
}
