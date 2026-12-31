@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraSpacing

class ChatMessageComponentTest {
    @Test fun senderAndTimeFollowTheParentSpacing() = runDesktopComposeUiTest(320, 440) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                AuroraTheme(ThemeMode.AuroraLight, spacing = AuroraSpacing(large = 21.dp)) {
                    Column {
                        AuroraChatMessage(AgentMessage("a", "Hello", "14:00"))
                        AuroraChatMessage(UserMessage("b", ChatDraft("Hi"), "14:01"))
                        AuroraChatMessage(AgentMessage("c", "Live", "14:02", status = ReplyStatus.Running))
                    }
                }
            }
        }
        val answer = onNodeWithTag("message-a").fetchSemanticsNode().boundsInRoot
        val prompt = onNodeWithTag("message-b").fetchSemanticsNode().boundsInRoot
        assertEquals(21f, answer.left)
        assertEquals(299f, prompt.right)
        val stamp = onNodeWithText("14:00", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val line = onNodeWithTag("message-text-a", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(stamp.top >= line.bottom)
        onNodeWithText("14:02", useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag("message-menu-a").assertDoesNotExist()
    }

    @Test fun bodySlotKeepsTimeAndTheBadgeDispatchesItsAction() = runDesktopComposeUiTest(520, 320) {
        var count by mutableIntStateOf(0)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraChatMessage(AgentMessage("slot", "Report", "18:23"), actions = listOf(
                    MessageAction("Save") { count++ },
                )) { BasicText("${it.text} $count", Modifier.testTag("custom-body")) }
            }
        }
        onNodeWithTag("custom-body").assertTextEquals("Report 0")
        onNodeWithText("18:23", useUnmergedTree = true).assertExists()
        val body = onNodeWithTag("message-slot")
        val original = body.fetchSemanticsNode().boundsInRoot
        body.performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(820)
        assertEquals(original, body.fetchSemanticsNode().boundsInRoot)
        onNodeWithTag("message-menu-slot").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(240)
        onNodeWithText("Save").performClick()
        onNodeWithTag("custom-body").assertTextEquals("Report 1")
    }

    @Test fun multipleSlotChildrenAndFooterStayInOrder() = runDesktopComposeUiTest(320, 540) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatMessage(AgentMessage("slot", "Report", "18:23")) {
                    BasicText("Report", Modifier.testTag("heading"))
                    BasicText("word ".repeat(24), Modifier.testTag("paragraph"))
                }
            }
        }
        val heading = onNodeWithTag("heading").fetchSemanticsNode().boundsInRoot
        val paragraph = onNodeWithTag("paragraph").fetchSemanticsNode().boundsInRoot
        val stamp = onNodeWithText("18:23").fetchSemanticsNode().boundsInRoot
        assertTrue(paragraph.top >= heading.bottom)
        assertTrue(stamp.top >= paragraph.bottom)
    }

    @Test fun addingAnErrorDoesNotReuseThePreviousTextWidth() = runDesktopComposeUiTest(320, 540) {
        var error by mutableStateOf<String?>(null)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraChatMessage(AgentMessage("reply", "Hi", "14:00", error = error))
            }
        }
        val body = onNodeWithTag("message-reply")
        val original = body.fetchSemanticsNode().boundsInRoot
        val details = "The server stopped before the entire reply was received."
        runOnIdle { error = details }
        mainClock.advanceTimeBy(900)
        val expanded = body.fetchSemanticsNode().boundsInRoot
        val notice = onNodeWithText(details, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val stamp = onNodeWithText("14:00", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(expanded.width > original.width)
        assertTrue(stamp.top >= notice.bottom)
    }
}
