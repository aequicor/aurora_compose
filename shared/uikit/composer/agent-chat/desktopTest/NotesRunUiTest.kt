@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class NotesRunUiTest {
    @Test fun replayAndCompletionPreserveTheUnsentDraft() {
        for (width in listOf(320, 960)) runDesktopComposeUiTest(width, 880) {
            showChat()
            scenario(20)
            val play = onNodeWithTag("notes-play")
            val next = onNodeWithTag("notes-next")
            val end = onNodeWithTag("notes-finish")
            val progress = onNodeWithTag("notes-progress")
            val editor = onNodeWithTag("chat-input")
            editor.performClick().performTextInput("После поиска")
            val first = play.fetchSemanticsNode().boundsInRoot
            progress.assertTextEquals("1 / 35")
            repeat(5) { next.performClick(); waitForIdle() }
            progress.assertTextEquals("6 / 35")
            onNodeWithTag("tool-plan-thought").assertIsDisplayed()
            chatCapture("notes-$width-thinking")
            mainClock.autoAdvance = false
            play.performClick()
            mainClock.advanceTimeBy(3950)
            play.performClick()
            mainClock.advanceTimeBy(264)
            val paused = progress.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            mainClock.advanceTimeBy(3510)
            assertEquals(paused, progress.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text])
            mainClock.autoAdvance = true
            onNodeWithTag("notes-speed").performClick()
            end.performClick()
            mainClock.advanceTimeBy(1100)
            waitForIdle()
            progress.assertTextEquals("35 / 35")
            editor.assertTextContains("После поиска")
            onNodeWithText("21/21", substring = true).assertExists()
            assertEquals(first, play.fetchSemanticsNode().boundsInRoot)
            chatCapture("notes-$width-final")
            mainClock.autoAdvance = false
            play.performClick()
            mainClock.advanceTimeBy(126)
            play.performClick()
            mainClock.advanceTimeBy(410)
            mainClock.autoAdvance = true
            waitForIdle()
            editor.assertTextContains("После поиска")
            progress.assertTextEquals("1 / 35")
        }
    }

    @Test fun theStandaloneHistoryDisplaysThinkingAndReplaysTheSameScript() = runDesktopComposeUiTest(700, 876) {
        val entry = GalleryCatalog.requireById("work-history")
        setContent { AuroraTheme(ThemeMode.AuroraLight) { entry.content() } }
        onNodeWithTag("tool-plan-thought").assertIsDisplayed()
        onNodeWithTag("tool-plan-thought").performClick()
        waitForIdle()
        onNodeWithTag("tool-output-plan-thought").assertIsDisplayed()
        chatCapture("notes-history-expanded")
        scenario(2)
        onNodeWithTag("notes-next").assertIsDisplayed()
        repeat(5) { onNodeWithTag("notes-next").performClick(); waitForIdle() }
        onNodeWithTag("tool-plan-thought").assertExists()
        onNodeWithTag("notes-finish").performClick()
        waitForIdle()
        onNodeWithTag("step-clear-search").assertDoesNotExist()
        onNodeWithText("21/21", substring = true).assertExists()
        onNodeWithTag("toggle-work-history").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag("step-clear-search").performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("tool-check-thought").performScrollTo().assertIsDisplayed()
        chatCapture("notes-history-end")
    }
}
