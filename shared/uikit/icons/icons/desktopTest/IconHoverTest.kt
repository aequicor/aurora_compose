@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.demos.IconsDemo
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.*

class IconHoverTest {
    @Test
    fun roundedIconTileClipsEveryInteraction() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(width = 490, height = 420) {
            setContent {
                AuroraTheme(theme) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) { IconsDemo() }
                }
            }
            val tile = onNodeWithText("Add")
            fun pixels() = tile.captureToImage().toPixelMap()
            val rest = pixels()
            val h = rest.height
            val w = rest.width
            val outside = rest[0, 0]
            assertNotEquals(outside, rest[8, h / 2], "resting shape must have rounded corners")
            fun checkCorners(stage: String) {
                val map = pixels()
                for (x in listOf(0, w - 1)) for (y in listOf(0, h - 1)) {
                    assertEquals(outside, map[x, y], "$theme $stage at ($x,$y)")
                }
            }
            tile.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(300)
            val capture = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
            File("build/visual-check").apply { mkdirs() }.resolve("icon-hover-$theme.png")
                .writeBytes(capture.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            assertNotEquals(rest[8, h / 2], pixels()[8, h / 2], "hover must be visible")
            checkCorners("hover")
            tile.performMouseInput { press() }
            mainClock.advanceTimeBy(180)
            checkCorners("press")
            tile.performMouseInput { release(); moveTo(Offset(w + 20f, h / 2f)) }
            mainClock.advanceTimeBy(320)
            checkCorners("selection")
            onNodeWithText("AuroraIcons.Add").assertExists()
            tile.assertIsSelected()
            val next = onNodeWithText("Aurora")
            next.assertIsNotSelected()
            next.performTouchInput { click() }
            tile.assertIsNotSelected()
            next.assertIsSelected()
        }
    }
}
