@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.chat.ReplyStatus
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.pages.ai_chat.work_history.answerEntries
import ru.aequicor.uikit.pages.ai_chat.work_history.longAnswerEntries
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*

class AnswerHandoffTest {
    @Test
    fun onlyTheLastTextMovesBelowHistoryInsideTheCard() {
        for (width in listOf(320, 1280)) for (mode in ThemeMode.entries) runDesktopComposeUiTest(width, 600) {
            var language by mutableStateOf(GalleryLanguage.Default)
            var status by mutableStateOf(ReplyStatus.Running)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(mode) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            AuroraAgentResponse(workMessage("story", answerEntries(), status))
                        }
                    }
                }
            }
            for (locale in GalleryLanguage.entries) {
                runOnIdle { language = locale; status = ReplyStatus.Running }
                waitForIdle()
                val text = AuroraStrings.ChatDemoReady.resolve(locale)
                val panel = hasAnyAncestor(hasTestTag("work-history-view"))
                onNode(hasText(text) and panel).assertIsDisplayed()
                val before = onNodeWithText(text).fetchSemanticsNode().boundsInRoot
                mainClock.autoAdvance = false
                runOnUiThread { status = ReplyStatus.Completed }
                mainClock.advanceTimeBy(128)
                onAllNodesWithText(text).assertCountEquals(1)
                val mid = onNodeWithText(text).fetchSemanticsNode().boundsInRoot
                chatCapture("answer-$width-$mode-$locale-mid")
                mainClock.autoAdvance = true
                waitForIdle()
                onNode(hasText(text) and hasAnyAncestor(hasTestTag("agent-response-card"))).assertIsDisplayed()
                val end = onNodeWithText(text).fetchSemanticsNode().boundsInRoot
                assertTrue(before.left > mid.left && mid.left > end.left, "$before $mid $end")
                assertTrue(before.top > mid.top && mid.top > end.top, "$before $mid $end")
                onNodeWithTag("toggle-work-story").performClick()
                onNode(hasText(AuroraStrings.ChatDemoDetails.resolve(locale)) and panel).assertIsDisplayed()
                onNode(hasText(AuroraStrings.ChatDemoAfter.resolve(locale)) and panel).assertIsDisplayed()
                onNode(hasText(text) and panel).assertDoesNotExist()
                onAllNodesWithText(text).assertCountEquals(1)
                chatCapture("answer-$width-$mode-$locale-open")
            }
        }
    }

    @Test
    fun formattingSurvivesCompletionAndReopening() {
        for (width in listOf(320, 459, 1280)) for (mode in ThemeMode.entries) runDesktopComposeUiTest(width, 1800) {
            var language by mutableStateOf(GalleryLanguage.Default)
            var status by mutableStateOf(ReplyStatus.Running)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(mode) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            AuroraAgentResponse(workMessage("long", longAnswerEntries(), status))
                        }
                    }
                }
            }
            val panel = hasAnyAncestor(hasTestTag("work-history-view"))
            for (locale in GalleryLanguage.entries) {
                runOnIdle { language = locale; status = ReplyStatus.Running }
                waitForIdle()
                val heading = AuroraStrings.WorkAnswerChanges.resolve(locale)
                val title = hasText(heading, substring = true)
                fun document() = onNode(title, useUnmergedTree = true)
                    .fetchSemanticsNode().config[SemanticsProperties.Text].single()
                fun checkReport() {
                    onAllNodes(title, useUnmergedTree = true).assertCountEquals(1)
                    assertFalse(document().text.contains("## "))
                    assertFalse(document().text.contains("**"))
                    assertTrue(document().spanStyles.isNotEmpty())
                    onNodeWithText("npm test -- searchNotes", substring = true, useUnmergedTree = true).assertIsDisplayed()
                }
                checkReport()
                val initial = document()
                onNode(title and panel, useUnmergedTree = true).assertIsDisplayed()
                if (locale == GalleryLanguage.Default) chatCapture("long-$width-$mode-before")
                runOnIdle { status = ReplyStatus.Completed }
                waitForIdle()
                checkReport()
                assertEquals(initial, document())
                onNode(title and panel, useUnmergedTree = true).assertDoesNotExist()
                if (locale == GalleryLanguage.Default) chatCapture("long-$width-$mode-after")
                onNodeWithTag("toggle-work-long").performClick()
                checkReport()
                onNodeWithText(AuroraStrings.ChatDemoAfter.resolve(locale)).assertIsDisplayed()
                if (locale == GalleryLanguage.Default) chatCapture("long-$width-$mode-open")
            }
        }
    }

    @Test
    fun seekBackToThePendingResult() = inspect("answer-handoff", 12, 29)

    @Test
    fun seekLongAnswerInBothDirections() = inspect("long-answer-handoff", 5, 9)

    private fun inspect(scenario: String, middleKey: Int, lastKey: Int) {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(1280, 960) {
            setContent {
                AuroraTheme(mode) { WorkbenchScreen(GalleryCatalog.requireById("work-history"), {}, compact = false) }
            }
            onNodeWithTag("storyboard-expand").performScrollTo().performClick()
            onNodeWithTag("scenario-$scenario").performScrollTo().performClick()
            waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag("motion-key-$lastKey").fetchSemanticsNodes().isNotEmpty() }
            val preview = hasAnyAncestor(hasTestTag("storyboard-panel"))
            fun seek(index: Int): Int {
                onNodeWithTag("motion-key-$index").performScrollTo().performClick()
                waitForIdle()
                if (scenario == "long-answer-handoff") {
                    val title = hasText(AuroraStrings.WorkAnswerChanges.ru, substring = true)
                    onNode(title and preview, useUnmergedTree = true).assertExists()
                    val tile = onNodeWithTag("motion-key-$index").fetchSemanticsNode().size
                    assertTrue(tile.height > tile.width * 2, "Long frame must show the whole document")
                }
                chatCapture("$scenario-player-$mode-$index")
                return onNode(hasTestTag("work-history-view") and preview).fetchSemanticsNode().size.height
            }
            val start = seek(0)
            val middle = seek(middleKey)
            val end = seek(lastKey)
            assertTrue(start > middle && middle > end)
            if (scenario == "long-answer-handoff") {
                val card = onNode(hasTestTag("work-history-demo") and preview)
                card.performTouchInput { swipeUp() }
                waitForIdle()
                val command = hasText("npm test -- searchNotes", substring = true)
                onNode(command and preview, useUnmergedTree = true).assertExists()
                onNode(hasText(AuroraStrings.ChatDemoReady.ru) and preview).assertDoesNotExist()
                chatCapture("long-scrolled-$mode")
            }
            assertEquals(start, seek(0))
        }
    }
}
