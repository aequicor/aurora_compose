@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*

class PromptViewportTest {
    @Test fun noBrightLineAtTopOfGlass() = runDesktopComposeUiTest(801, 400) {
        val state = AgentChatState("edge")
        val services = ChatServices(files = ChatFileAccess(pick = { emptyList() }))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), services)
            }
        }
        val bounds = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot
        val image = captureToImage()
        val pixels = image.toPixelMap()
        val top = bounds.top.toInt()
        val path = java.io.File("build/visual-gate/prompt/edge.png")
        path.parentFile.mkdirs()
        org.jetbrains.skia.Image.makeFromBitmap(image.asSkiaBitmap()).use { snapshot ->
            checkNotNull(snapshot.encodeToData()).use { path.writeBytes(it.bytes) }
        }
        for (x in 270..530) {
            val fill = pixels[x, top + 3]
            for (y in top..top + 1) {
                val edge = pixels[x, y]
                assertTrue(maxOf(edge.red - fill.red, edge.green - fill.green, edge.blue - fill.blue) <= 3.01f / 255,
                    "Bright line at ($x, $y): $edge / $fill")
            }
        }
    }

    @Test fun glassBlursTheBackdropAndKeepsItsTint() = runDesktopComposeUiTest(520, 180) {
        val state = AgentChatState("glass")
        var stripes by mutableStateOf(true)
        var dark by mutableStateOf(false)
        setContent {
            AuroraTheme(if (dark) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().drawBehind {
                    drawRect(Color.Black)
                    if (stripes) for (x in 0..520 step 8) {
                        drawRect(Color.White, Offset(x.toFloat(), 0f), Size(4f, size.height))
                    }
                }, contentAlignment = Alignment.Center) {
                    AuroraPromptComposer(state, {})
                }
            }
        }
        for (mode in listOf(false, true)) {
            runOnIdle { dark = mode; stripes = true }
            waitForIdle()
            val pixels = captureToImage().toPixelMap()
            val center = (200..320).map { pixels[it, 90].red }
            assertTrue(center.max() - center.min() < .03f, "Sharp background under glass: ${center.take(8)}")
            runOnIdle { stripes = false }
            waitForIdle()
            val solid = captureToImage().toPixelMap()[240, 90].red
            assertTrue(center.average() - solid > .04, "Opaque surface: $mode")
        }
    }

    @Test fun composerKeepsPageStillOnNewLine() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, if (width == 320) 620 else 300) {
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    WorkbenchScreen(GalleryCatalog.requireById("prompt-composer"), {}, compact = width == 320)
                }
            }
            val live = hasAnyAncestor(hasTestTag("live-preview"))
            val input = onNode(hasTestTag("chat-input") and live)
            input.performScrollTo().performClick()
            mainClock.advanceTimeBy(700)
            fun bottom() = onNode(hasTestTag("chat-composer") and live).fetchSemanticsNode().let {
                it.positionInRoot.y + it.size.height
            }
            val y = bottom()
            repeat(14) {
                input.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Enter) } }
                input.performTextInput("Next line")
                mainClock.advanceTimeBy(400)
                assertEquals(y, bottom(), "width=$width, break=$it")
            }
            onNodeWithTag("prompt-scrollbar").assertIsDisplayed()
        }
    }

    @Test fun thumbTracksOverflowAndDisappearsForShortText() = runDesktopComposeUiTest(440, 400) {
        val state = AgentChatState("scroll")
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Color.DarkGray), contentAlignment = Alignment.BottomCenter) {
                    AuroraPromptComposer(state, {})
                }
            }
        }
        val input = onNodeWithTag("chat-input")
        val thumb = onNodeWithTag("prompt-scrollbar")
        thumb.assertDoesNotExist()
        input.performClick().performTextInput((1..50).joinToString("\n") { "Line $it" })
        mainClock.advanceTimeBy(600)
        val end = thumb.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        thumb.performTouchInput { swipeUp(startY = center.y, endY = center.y - 45f) }
        mainClock.advanceTimeBy(400)
        val moved = thumb.fetchSemanticsNode().boundsInRoot
        assertTrue(moved.top < end.top, "$end -> $moved")
        assertTrue(moved.left >= input.fetchSemanticsNode().boundsInRoot.right)
        input.performTextReplacement("Short")
        mainClock.advanceTimeBy(600)
        thumb.assertDoesNotExist()
    }
}
