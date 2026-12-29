@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.*

class HoverEffectTest {
    @Test
    fun shapesShareHoverWithoutChangingSelection() = runDesktopComposeUiTest(width = 1200, height = 910) {
        setContent { TestGallery() }
        onNodeWithText("Effects").performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("catalog-card-hover-effect").performClick()
        for (name in listOf("Circle", "Tile", "Pill")) {
            val target = onNodeWithContentDescription(name)
            val before = target.captureToImage().toPixelMap()
            target.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(300)
            val after = target.captureToImage().toPixelMap()
            assertEquals(before[0, 0], after[0, 0], name)
            assertNotEquals(before[8, before.height / 2], after[8, after.height / 2], name)
            target.assertIsNotSelected()
        }
        val circle = onNodeWithContentDescription("Circle")
        circle.requestFocus()
        circle.performKeyInput { pressKey(Key.Enter) }
        circle.assertIsSelected()
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check").apply { mkdirs() }.resolve("hover-effect.png")
            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        onNodeWithText("Open in Motion →").assertDoesNotExist()
        onNodeWithTag("storyboard-expand").performScrollTo().performClick()
        onNodeWithText("Open in Motion →").performScrollTo().performClick()
        onNodeWithTag("storyboard-overlay").assertDoesNotExist()
        onNodeWithTag("scenario-hover").assertExists()
        onNodeWithTag("motion-player").performScrollTo().assertIsDisplayed()
    }
}
