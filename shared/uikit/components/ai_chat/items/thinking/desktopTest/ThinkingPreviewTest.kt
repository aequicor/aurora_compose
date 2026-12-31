@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.theme.*

class ThinkingPreviewTest {
    @Test fun onlyNonBlankLinesOccupyThePreview() = runDesktopComposeUiTest(1010, 222) {
        val dir = File("build/visual-gate/thinking-lines").apply { mkdirs() }
        val pass = System.getenv("THINKING_PASS")
        val source = "1) sdas\n2) dsdasdas\n3) dfsdfsd\n\nddsf"
        var value by mutableStateOf(source)
        var streaming by mutableStateOf(true)
        var markdown by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(start = 35.dp, top = 22.dp)) {
                    AuroraThinking(value, Modifier.width(512.dp), streaming = streaming, markdown = markdown)
                    Spacer(Modifier.fillMaxWidth().height(4.dp).testTag("after-thinking"))
                }
            }
        }
        fun capture(name: String) {
            waitForIdle()
            if (pass != null) Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { dir.resolve("pass-$pass-$name.png").writeBytes(it.bytes) }
            }
        }
        val title = onNodeWithTag("tool-thinking")
        val origin = title.fetchSemanticsNode().boundsInRoot
        mainClock.advanceTimeBy(900)
        capture("open")
        mainClock.autoAdvance = false
        val heights = mutableListOf<Int>()
        fun tick() {
            mainClock.advanceTimeByFrame()
            waitForIdle()
            assertEquals(origin, title.fetchSemanticsNode().boundsInRoot)
            heights += onNodeWithTag("after-thinking").fetchSemanticsNode().boundsInRoot.top.toInt()
        }
        tick()
        title.performClick()
        repeat(28) { tick() }
        capture("share")
        onNodeWithTag("tool-output-thinking").assertIsDisplayed()
        title.performClick()
        repeat(28) { tick() }
        mainClock.autoAdvance = true
        if (pass != null) dir.resolve("pass-$pass-heights.csv").writeText(heights.joinToString("\n"))
        assertEquals(heights.first(), heights.last())
        assertTrue(heights.take(29).zipWithNext().all { (a, b) -> b >= a }, heights.toString())
        assertTrue(heights.drop(28).zipWithNext().all { (a, b) -> b <= a }, heights.toString())
        onNodeWithText("dfsdfsd\nddsf", substring = true, useUnmergedTree = true).assertExists()
        runOnIdle { markdown = false; value = "\nFirst\n \t\nSecond\n\nThird\n  \n" }
        mainClock.advanceTimeBy(1200)
        onNodeWithText("First\nSecond\nThird", useUnmergedTree = true).assertExists()
        title.performClick()
        mainClock.advanceTimeBy(600)
        onNodeWithText(value, useUnmergedTree = true).assertExists()
        runOnIdle { streaming = false }
        title.performClick()
        mainClock.advanceTimeBy(600)
        onNodeWithText("First\nSecond\nThird", useUnmergedTree = true).assertExists()
    }
}
