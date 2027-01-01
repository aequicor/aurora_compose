@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*

class ConversationMotionTest {
    @Test fun thePromptRemainsReadableAsTheHeadingComesAndGoes() {
        val errors = mutableListOf<String>()
        for (width in listOf(320, 424, 600, 760, 976, 1280)) runDesktopComposeUiTest(width, 890) {
            showChat()
            mainClock.advanceTimeBy(900)
            val question = onNodeWithTag("message-question")
            val answer = onNodeWithTag("message-result")
            val time = onNodeWithText("10:24", useUnmergedTree = true)
            val initial = question.fetchSemanticsNode().boundsInRoot
            val original = answer.fetchSemanticsNode().boundsInRoot
            assertEquals(12f, original.top - initial.bottom, "gap at $width")
            chatCapture("pair-$width-rest")
            answer.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(925)
            val header = onNodeWithTag("toggle-work-result")
            val rect = header.fetchSemanticsNode().boundsInRoot
            chatCapture("pair-$width-hover")
            if (rect.overlaps(time.fetchSemanticsNode().boundsInRoot)) errors += "$width covers time on hover"
            val point = Offset(rect.left + 20, rect.center.y)
            repeat(2) { n ->
                onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(point); press(); release() }
                mainClock.advanceTimeBy(650)
                waitForIdle()
                val after = header.fetchSemanticsNode().boundsInRoot
                if (rect.top != after.top || rect.left != after.left) errors += "$width target moved $rect to $after"
                if (n == 0) onNodeWithTag("step-compile").assertExists()
                else onNodeWithTag("step-compile").assertDoesNotExist()
                chatCapture("pair-$width-$n")
            }
            onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput { moveTo(Offset(5f, 842f)) }
            mainClock.advanceTimeBy(960)
            assertEquals(initial, question.fetchSemanticsNode().boundsInRoot)
            assertEquals(original, answer.fetchSemanticsNode().boundsInRoot)
        }
        assertTrue(errors.isEmpty(), errors.joinToString())
    }
}
