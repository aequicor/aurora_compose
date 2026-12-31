@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*

class FractionalIslandTest {
    @Test fun fractionalDisplayScalesAndCustomThemeDoNotExposeBackingLayers() {
        val entry = GalleryCatalog.requireById("agent-chat")
        for (scale in listOf(1.25f, 1.5f, 1.75f)) runDesktopComposeUiTest(1280, 900) {
            var theme by mutableStateOf(ThemeMode.AuroraLight)
            var palette by mutableStateOf(AuroraPalette.Classic)
            var custom by mutableStateOf(false)
            var face = 0
            val spacing = AuroraSpacing(small = 11.dp, medium = 14.dp, large = 21.dp)
            val shape = AuroraShapes(small = RoundedCornerShape(10.dp), large = RoundedCornerShape(21.dp))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) {
                    AuroraTheme(theme, palette = palette,
                        shapes = if (custom) shape else AuroraShapes(),
                        spacing = if (custom) spacing else AuroraSpacing(),
                        motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO)) {
                        AuroraTheme(theme) {
                            face = Aurora.colors.chatComposer.toArgb()
                            entry.content()
                        }
                    }
                }
            }
            val input = onNodeWithTag("chat-input")
            val composer = onNodeWithTag("chat-composer")
            fun sample(label: String): List<Int> {
                waitForIdle()
                val b = composer.fetchSemanticsNode().boundsInRoot
                val bar = onNodeWithTag("chat-settings").fetchSemanticsNode().boundsInRoot
                val stage = onNodeWithTag("agent-chat").fetchSemanticsNode().boundsInRoot
                val image = captureToImage().toPixelMap()
                val bottom = if (custom) 14 else 12
                val padding = if (custom) 14 else 12
                assertEquals((bottom * scale).roundToInt(), (stage.bottom - b.bottom).roundToInt(), label)
                val header = onNodeWithTag("chat-header").fetchSemanticsNode().boundsInRoot
                assertEquals((padding * scale).roundToInt(), (header.top - stage.top).roundToInt(), label)
                assertEquals(header.top + (32 * scale).roundToInt() + ((if (custom) 11 else 8) * scale).roundToInt(), bar.top, label)
                val inset = (3 * scale).roundToInt()
                val center = b.center.x.roundToInt()
                val top = b.top.roundToInt()
                val end = b.bottom.roundToInt()
                var changes = 0
                // Scan straight through the input and through the space between selector glyphs.
                for (x in center until center + 108) for (y in top+inset until end-inset) {
                    val a = image[x, y]
                    val b = image[x, y + 1]
                    if (maxOf(kotlin.math.abs(a.red - b.red), kotlin.math.abs(a.green - b.green),
                            kotlin.math.abs(a.blue - b.blue)) > .025f) changes++
                }
                val l = bar.left.toInt() + (14 * scale).roundToInt()
                val r = bar.right.toInt() - (14 * scale).roundToInt()
                for (x in l until r) {
                    for (y in listOf(bar.top.toInt() + inset, bar.bottom.toInt() - inset)) {
                        val color = image[x, y]
                        val adjacent = image[x + 1, y]
                        if (maxOf(kotlin.math.abs(color.red - adjacent.red),
                                kotlin.math.abs(color.green - adjacent.green),
                                kotlin.math.abs(color.blue - adjacent.blue)) > .025f) changes++
                    }
                }
                assertEquals(0, changes, "$scale $palette $theme $label")
                // Include the actual rim and the outer shadow in focus and press comparisons.
                return (top-inset until end+inset).map { y -> image[center, y].toArgb() }
            }
            for (p in AuroraPalette.entries) for (mode in ThemeMode.entries) {
                runOnIdle { palette = p; theme = mode; custom = false }
                val idle = sample("idle")
                input.performMouseInput { moveTo(center); press() }
                assertEquals(idle, sample("pressed"))
                input.performMouseInput { release() }
                input.assertIsFocused()
                assertEquals(idle, sample("released"))
                input.performKeyInput { pressKey(Key.Tab) }
                assertEquals(idle, sample("Tab"))
                input.performKeyInput { keyDown(Key.ShiftLeft); pressKey(Key.Tab); keyUp(Key.ShiftLeft) }
                input.assertIsFocused()
                assertEquals(idle, sample("Shift+Tab"))
                runOnIdle { custom = true }
                sample("custom")
                val panel = composer.fetchSemanticsNode().boundsInRoot
                val edge = captureToImage().toPixelMap()[panel.left.toInt() + 2, panel.top.toInt() + 2]
                assertTrue(edge.toArgb() != face)
            }
        }
    }
}
