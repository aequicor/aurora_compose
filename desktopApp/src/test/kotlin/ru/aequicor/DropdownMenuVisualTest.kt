package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.demos.DropdownMenuDemo
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class DropdownMenuVisualTest {
    private val outputDir = File("build/visual-check").apply { mkdirs() }

    private fun save(image: androidx.compose.ui.graphics.ImageBitmap, name: String) {
        val data = Image.makeFromBitmap(image.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG) ?: error("encode failed")
        File(outputDir, name).writeBytes(data.bytes)
    }

    @Test
    fun captureInitialAndOpen() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Aurora.colors.background),
                ) {
                    DropdownMenuDemo()
                }
            }
        }
        waitForIdle()
        save(captureToImage(), "01-closed.png")

        mainClock.autoAdvance = false
        onNodeWithText("Параметры").performMouseInput { click(center) }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(40)
        save(captureToImage(), "02-opening-40ms.png")
        mainClock.autoAdvance = true
        waitForIdle()
        save(captureToImage(), "03-open.png")
    }

    @Test
    fun explorePointerFlow() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Aurora.colors.background),
                ) {
                    DropdownMenuDemo()
                }
            }
        }
        waitForIdle()
        val anchorNode = onNodeWithText("Параметры")
        val anchorBounds = anchorNode.fetchSemanticsNode().boundsInRoot
        println("OPTIONS BOUNDS: $anchorBounds")
        fun moveWindowMouse(x: Float, y: Float) {
            anchorNode.performMouseInput {
                moveTo(Offset(x - anchorBounds.left, y - anchorBounds.top))
            }
        }
        anchorNode.performMouseInput { click(center) }
        waitForIdle()
        save(captureToImage(), "04-open-panel-focus.png")

        val billingBounds = onNodeWithText("Оплата").fetchSemanticsNode().boundsInRoot
        println("BILLING BOUNDS: $billingBounds")
        moveWindowMouse(billingBounds.center.x, billingBounds.center.y)
        waitForIdle()
        save(captureToImage(), "05-hover-billing.png")

        val settingsBounds = onNodeWithText("Настройки").fetchSemanticsNode().boundsInRoot
        mainClock.autoAdvance = false
        moveWindowMouse(settingsBounds.center.x, settingsBounds.center.y)
        mainClock.advanceTimeBy(32)
        save(captureToImage(), "06-glide-mid.png")
        mainClock.autoAdvance = true
        waitForIdle()
        save(captureToImage(), "07-hover-settings.png")

        val shareBounds = onNodeWithText("Поделиться").fetchSemanticsNode().boundsInRoot
        println("SHARE BOUNDS: $shareBounds")
        moveWindowMouse(shareBounds.center.x, shareBounds.center.y)
        waitForIdle()
        save(captureToImage(), "08-hover-share.png")
        // wait for the 100 ms hover open delay plus the opening animation
        mainClock.advanceTimeBy(300)
        mainClock.advanceTimeBy(300)
        waitForIdle()
        save(captureToImage(), "09-submenu-open.png")

        val copyLinkBounds = onNodeWithText("Копировать ссылку").fetchSemanticsNode().boundsInRoot
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText("Копировать ссылку", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(layouts)) }
        assertFalse(layouts.single().isLineEllipsized(0), "The localized action must fit the submenu")
        val start = shareBounds.center
        val end = copyLinkBounds.center
        mainClock.autoAdvance = false
        for (step in 1..10) {
            val t = step / 10f
            moveWindowMouse(start.x + (end.x - start.x) * t, start.y + (end.y - start.y) * t)
            mainClock.advanceTimeBy(16)
            if (step == 5) {
                save(captureToImage(), "10-submenu-corridor-mid.png")
            }
        }
        mainClock.autoAdvance = true
        waitForIdle()
        save(captureToImage(), "11-submenu-copy-link-hover.png")
    }
}
