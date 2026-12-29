@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.*
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*

class CardStoryboardTest {
    @Test
    fun timelineContainsBothInteractions() {
        val profile = GalleryCatalog.requireById("card").page.spec!!.motion!!
        assertEquals(listOf("press-expand"), profile.scenarios)
        for (mode in listOf("light", "dark")) {
            val rows = File("../shared/uikit/components/card/assets/motion/press-expand-$mode.tsv").readLines()
            val markers = rows.first().split('\t').drop(4).map(String::toInt)
            val frames = rows.drop(1).map { row ->
                row.split('\t').drop(1).associate { it.substringBefore('=') to it.substringAfter('=').toFloat() }
            }
            val heights = frames.map { it.getValue("height") }
            val scales = frames.map { it.getValue("scale") }
            val expanded = heights.indexOf(heights.max())
            assertEquals(heights.first(), heights.last())
            assertEquals(1f, scales.first())
            assertEquals(1f, scales.last(), .001f)
            assertTrue(heights.max() > heights.first())
            assertTrue(markers.any { it < expanded && scales[it] < .99f && heights[it] == heights.first() })
            assertTrue(markers.any { it >= expanded && scales[it] < .99f && heights[it] == heights.max() })
            assertTrue((1 until expanded).any { scales[it] < .999f && heights[it] > heights[it - 1] })
            assertTrue((expanded + 1..heights.lastIndex).any { scales[it] < .999f && heights[it] < heights[it - 1] })
        }
    }

    @Test
    fun nativePreviewMatchesRecordedPixels() {
        for (density in listOf(1, 2)) runDesktopComposeUiTest(width = 940 * density, height = 1120 * density) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density.toFloat(), 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            WorkbenchScreen(GalleryCatalog.requireById("motion-card"), {})
                        }
                    }
                }
            }
            val frame = onNodeWithTag("motion-frame")
            onNodeWithTag("motion-key-27").performScrollTo().performClick()
            assertEquals(372 * density, frame.captureToImage().width)
            onNodeWithTag("motion-native").performScrollTo().performClick()
            frame.performScrollTo()
            waitForIdle()
            val shown = frame.captureToImage()
            assertEquals(744, shown.width)
            assertEquals(368, shown.height)
            val pixels = shown.asSkiaBitmap()
            val source = ImageIO.read(File("../shared/uikit/components/card/assets/motion/press-expand-light.png"))
            var different = 0
            for (y in 0 until shown.height) for (x in 0 until shown.width) {
                if (pixels.getColor(x, y) != source.getRGB(27 % 5 * shown.width + x, 27 / 5 * shown.height + y)) different++
            }
            val output = File("build/visual-check").apply { mkdirs() }
            val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
            output.resolve("card-storyboard-${density}x.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            assertEquals(0, different, "Pixels changed at 1:1, display density $density")
        }
    }
}
