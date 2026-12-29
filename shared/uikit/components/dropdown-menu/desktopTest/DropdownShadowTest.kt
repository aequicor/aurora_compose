@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import androidx.compose.ui.graphics.asSkiaBitmap
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

class DropdownShadowTest {
    @Test
    fun fractionalOpacityKeepsShadowOutsideRoundedPanel() {
        for (density in 1..2) runDesktopComposeUiTest(width = 440 * density, height = 280 * density) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density.toFloat(), 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background).padding(top = 20.dp),
                            contentAlignment = Alignment.TopCenter) {
                            AuroraDropdownMenu {
                                AuroraDropdownMenuTrigger("Aurora")
                                AuroraDropdownMenuContent(
                                    modifier = Modifier.width(264.dp).testTag("panel"),
                                    align = AuroraDropdownMenuAlign.Center,
                                ) {
                                    AuroraDropdownMenuItem("Profile", onClick = {})
                                    AuroraDropdownMenuItem("Settings", onClick = {})
                                    AuroraDropdownMenuItem("Share", onClick = {})
                                }
                            }
                        }
                    }
                }
            }
            val trigger = onNodeWithText("Aurora")
            waitForIdle()
            mainClock.autoAdvance = false
            val start = mainClock.currentTime
            trigger.performMouseInput { moveTo(center); press(); release() }
            fun sample(elapsed: Long): List<Int> {
                while (mainClock.currentTime - start < elapsed) mainClock.advanceTimeByFrame()
                waitForIdle()
                val panel = onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
                val screenshot = captureToImage()
                val file = File("build/visual-gate").apply { mkdirs() }.resolve("popup-${density}x-$elapsed.png")
                file.writeBytes(Image.makeFromBitmap(screenshot.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                val pixels = screenshot.toPixelMap()
                fun value(x: Int, y: Int) = (pixels[x, y].green * 255).roundToInt()
                val bottom = panel.bottom.roundToInt()
                val center = panel.center.x.roundToInt()
                val left = panel.left.roundToInt()
                val right = panel.right.roundToInt() - 1
                val background = value(center, bottom + 36 * density)
                val below = value(center, bottom + 3 * density)
                assertTrue(background - below >= 10, "Missing shadow below panel at $elapsed ms: $below / $background")
                for (x in listOf(left, right)) {
                    val outside = value(x, bottom + density)
                    val inside = value(x, bottom - density)
                    assertTrue(abs(outside - inside) <= 3, "Hard corner at $elapsed ms: $inside → $outside")
                }
                return listOf(left, center, right).map { value(it, bottom + 2 * density) }
            }
            val mid = sample(160)
            val settled = sample(304)
            assertTrue(mid.zip(settled).all { (a, b) -> abs(a - b) <= 3 }, "Shadow popped in: $mid → $settled")
            mainClock.autoAdvance = true
        }
    }
}
