package ru.aequicor

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraTypography
import ru.aequicor.uikit.tokens.auroraDarkColors
import ru.aequicor.uikit.tokens.auroraLightColors
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AuroraThemeTest {
    @OptIn(ExperimentalTextApi::class)
    @Test
    fun desktopTextUsesHeartbeatScaleInBothModes() = runDesktopComposeUiTest(width = 1100, height = 850) {
        val mode = mutableStateOf(ThemeMode.AuroraLight)
        setContent {
            AuroraTheme(mode.value) {
                WorkbenchScreen(GalleryCatalog.requireById("typography"), onOpenComponent = {})
            }
        }
        val report = File("build/visual-check").apply { mkdirs() }.resolve("aurora-type.csv")
        report.printWriter().use { out ->
            out.println("mode,role,fontSizeSp,lineHeightSp,weight,color")
            for (theme in listOf(ThemeMode.AuroraLight, ThemeMode.AuroraDark)) {
                runOnUiThread { mode.value = theme }
                waitForIdle()
                val colors = if (theme.isDark) auroraDarkColors() else auroraLightColors()
                fun checkText(label: String, size: Int, line: Int, color: Color) {
                    val layouts = mutableListOf<TextLayoutResult>()
                    onNodeWithText(label, useUnmergedTree = true)
                        .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(layouts)) }
                    val style = layouts.single().layoutInput.style
                    out.println("$theme,$label,${style.fontSize.value},${style.lineHeight.value}," +
                        "${style.fontWeight?.weight},#%06X".format(style.color.toArgb() and 0xFFFFFF))
                    assertEquals(size.sp, style.fontSize, label)
                    assertEquals(line.sp, style.lineHeight, label)
                    assertEquals(FontWeight.Normal, style.fontWeight, label)
                    assertEquals(color, style.color, label)
                    val raster = assertNotNull(style.platformStyle?.paragraphStyle?.fontRasterizationSettings, label)
                    assertEquals(FontRasterizationSettings.PlatformDefault.hinting, raster.hinting, label)
                    assertTrue(raster.subpixelPositioning, label)
                    assertTrue(raster.smoothing != FontSmoothing.None, label)
                }
                checkText("Крупный заголовок", 22, 28, colors.textPrimary)
                checkText("Заголовок раздела", 18, 24, colors.textPrimary)
                checkText("Заголовок панели", 15, 20, colors.textPrimary)
                onNodeWithText("Стили текста от крупного заголовка до подписи.").assertDoesNotExist()
                checkText("Основной текст для описаний и пояснений", 15, 22, colors.textSecondary)
                checkText("Пример", 14, 20, colors.textPrimary)
                checkText("Подпись и метаданные", 12, 16, colors.textTertiary)
            }
        }
    }

    @Test
    fun touchTextUsesTheLargerHeartbeatReadingScale() {
        val typography = AuroraTypography.heartbeat(FontFamily.SansSerif, touch = true)
        assertEquals(16.sp, typography.bodyLarge.fontSize)
        assertEquals(24.sp, typography.body.lineHeight)
        assertEquals(16.sp, typography.detail.fontSize)
        assertEquals(14.sp, typography.label.fontSize)
        assertEquals(13.sp, typography.caption.fontSize)
    }

    @Test
    fun foregroundAndBackgroundPairsStayReadable() {
        fun checkContrast(ink: Color, surface: Color) {
            val a = ink.luminance() + 0.05f
            val b = surface.luminance() + 0.05f
            assertTrue(maxOf(a, b) / minOf(a, b) >= 4.5f, "$ink on $surface")
        }
        for (colors in listOf(auroraLightColors(), auroraDarkColors())) {
            with(colors) {
                checkContrast(onPrimary, primary)
                checkContrast(onPrimaryContainer, primaryContainer)
                checkContrast(onSuccess, success)
                checkContrast(textPrimary, menuSurface)
                checkContrast(danger, menuSurface)
                for (ink in listOf(textPrimary, textSecondary, textTertiary, success, warning, danger, info)) {
                    checkContrast(ink, background)
                    checkContrast(ink, surfaceContainer)
                }
            }
        }
    }
}
