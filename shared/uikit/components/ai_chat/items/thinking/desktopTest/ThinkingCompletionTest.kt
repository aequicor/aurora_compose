@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.auroraToolResult
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.theme.*

class ThinkingCompletionTest {
    @Test fun lastLinesFadeBeforeTheFirstWordsReturn() {
        for (lazy in listOf(false, true)) for (mode in ThemeMode.entries) runDesktopComposeUiTest(360, 136) {
            val text = "First words of the plan\n\nSecond line here\nThird live line\nLast line of work"
            var running by mutableStateOf(true)
            setContent {
                AuroraTheme(mode) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        if (lazy) {
                            val event = ToolEvent("thinking", "Plan",
                                if (running) WorkStatus.Running else WorkStatus.Completed,
                                ToolKind.Think, listOf(ToolContent.Text(text)))
                            LazyColumn { auroraToolResult(event, expanded = false, onExpandedChange = {}) }
                        } else AuroraThinking(text, streaming = running, markdown = false)
                    }
                }
            }
            val preview = onNodeWithTag("tool-preview-thinking")
            val origin = preview.fetchSemanticsNode().boundsInRoot
            val top = origin.top.roundToInt()
            val split = origin.center.y.roundToInt()
            val bottom = origin.bottom.roundToInt()
            fun sample(): Pair<Float, Float> {
                waitForIdle()
                assertEquals(origin, preview.fetchSemanticsNode().boundsInRoot)
                val pixels = captureToImage().toPixelMap()
                val paper = pixels[350, top].red
                fun ink(start: Int, end: Int): Float {
                    var total = 0f
                    for (y in start until end) for (x in 46 until 330) total += abs(pixels[x, y].red - paper)
                    return total
                }
                return ink(top, split) to ink(split, bottom)
            }
            mainClock.autoAdvance = false
            val tail = sample()
            runOnUiThread { running = false }
            val trace = List(26) { index ->
                mainClock.advanceTimeByFrame()
                val value = sample()
                if (index in listOf(0, 3, 7, 10, 13, 25)) chatCapture("thinking-finish-$lazy-$mode-$index")
                value
            }
            val head = trace.last()
            val point = trace.indices.minBy { trace[it].first + trace[it].second }
            File("build/visual-check/agent-chat/thinking-finish-$lazy-$mode.csv").writeText(
                "frame,first,second\n" + trace.mapIndexed { i, pair -> "$i,${pair.first},${pair.second}" }.joinToString("\n"))
            assertTrue(tail.first > 0 && head.first > 0 && head.second > 0)
            assertTrue(point > 0 && trace[point].first < head.first * .1f, trace.toString())
            assertTrue(trace.take(point).any { it.first in tail.first * .15f..tail.first * .9f }, trace.toString())
            assertTrue(trace.drop(point).any { it.first / head.first > it.second / head.second + .15f }, trace.toString())
            assertEquals(head, trace[trace.lastIndex - 1])
            mainClock.autoAdvance = true
        }
    }

    @Test fun openingDuringCompletionCancelsTheReplayAndKeepsTheFullDocument() =
        runDesktopComposeUiTest(320, 360) {
            var running by mutableStateOf(true)
            val text = "First\nSecond\nThird\nLast"
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraThinking(text, streaming = running, markdown = false)
                }
            }
            mainClock.autoAdvance = false
            runOnUiThread { running = false }
            mainClock.advanceTimeBy(48)
            onNodeWithTag("tool-thinking").performClick()
            mainClock.advanceTimeBy(450)
            onNodeWithTag("tool-output-thinking").assertIsDisplayed()
            onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
            mainClock.autoAdvance = true
        }
}
