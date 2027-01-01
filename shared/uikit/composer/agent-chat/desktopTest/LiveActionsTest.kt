@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.Test
import kotlin.test.assertTrue
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S

class LiveActionsTest {
    @Test fun oneMenuForAllVisibleFragmentsKeepsTheStageOpen() = runDesktopComposeUiTest(640, 1400) {
        val calls = List(10) {
            ToolEvent("call-$it", "Search $it", WorkStatus.Completed, ToolKind.Search,
                listOf(ToolContent.Text("Query $it")))
        }
        val stage = WorkStep("active", "Search", WorkStatus.Running, calls)
        val reply = AgentMessage("agent", steps = listOf(stage), status = ReplyStatus.Running)
        val state = AgentChatState(ChatSnapshot("work", listOf(reply),
            turn = ChatTurn(ChatAttempt("work", 1), null, reply.id)))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(),
                    slots = ChatSlots(expandedWork = emptySet(), liveWorkActions = true))
            }
        }
        val badge = onNodeWithTag("message-menu-agent")
        val step = onNodeWithTag("step-active")
        onNodeWithTag("tool-call-5").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(1000)
        assertTrue(badge.fetchSemanticsNode().boundsInRoot.top <= step.fetchSemanticsNode().boundsInRoot.top)
        badge.performClick()
        onNodeWithText(S.ChatExpandAll.ru).performClick()
        onNodeWithTag("tool-output-call-5").assertExists()
        onNodeWithTag("tool-call-5").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(1000)
        badge.performClick()
        onNodeWithText(S.ChatCollapseAll.ru).performClick()
        mainClock.advanceTimeBy(800)
        onNodeWithTag("tool-output-call-5").assertDoesNotExist()
        step.assertIsDisplayed()
    }
}
