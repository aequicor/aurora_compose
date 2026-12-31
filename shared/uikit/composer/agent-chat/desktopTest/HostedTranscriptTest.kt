@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class HostedTranscriptTest {
    private val messages = List(50) { AgentMessage("r$it", "paragraph $it") }
    private val original = ChatSnapshot("chat", messages, ChatDraft("next draft"))

    @Test fun aReadOnlyJournalKeepsItsHeaderAndDecisionPanel() = runDesktopComposeUiTest(320, 540) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                val state = rememberHostedAgentChatState(ChatSnapshot("journal")) { fail("Unexpected draft") }
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), slots = ChatSlots(
                    readOnly = true, top = { Text("Experiment") }, empty = { Text("Starting") },
                    aboveComposer = { Text("Review proposal") },
                ))
            }
        }
        onNodeWithTag("chat-input").assertDoesNotExist()
        listOf("Experiment", "Starting", "Review proposal").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test fun restoringReadingPositionAndRepeatedJumpsAreIndependent() = runDesktopComposeUiTest(580, 480) {
        val seen = mutableListOf<Pair<String?, Int>>()
        var sequence by mutableLongStateOf(0L)
        var completed = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                val state = rememberHostedAgentChatState(original) {}
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), slots = ChatSlots(
                    initialAnchor = ChatReadingAnchor("r23", 12),
                    onReadingPosition = { id, offset -> seen += id to offset },
                    navigateTo = if (sequence == 0L) null else MessageReference("r3", "paragraph 3"),
                    navigationSequence = sequence,
                    onNavigated = { completed++ },
                ))
            }
        }
        waitForIdle()
        assertEquals("r23" to 12, seen.last())
        repeat(2) {
            runOnIdle { sequence++ }
            mainClock.advanceTimeBy(3_500)
            waitForIdle()
            onNodeWithTag("message-r3").assertIsDisplayed()
            assertEquals(it + 1, completed)
        }
    }

    @Test fun anUpdateDoesNotReplaySendsAndSwitchingChatResetsTheEditor() =
        runDesktopComposeUiTest(580, 540) {
            var host by mutableStateOf(original)
            val sent = mutableListOf<ChatAction>()
            val edits = mutableListOf<ChatDraft>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    val state = rememberHostedAgentChatState(host) { edits += it }
                    AuroraAgentChat(state, { sent += it }, Modifier.fillMaxSize())
                }
            }
            onNodeWithTag("chat-input").performTextReplacement("unsent")
            runOnIdle { host = host.copy(messages = host.messages + AgentMessage("more", "result")) }
            waitForIdle()
            onNodeWithTag("chat-input").assertTextContains("unsent")
            onNodeWithTag("chat-send").performClick()
            runOnIdle { host = ChatSnapshot("different", draft = ChatDraft("new chat")) }
            waitForIdle()
            onNodeWithTag("chat-input").assertTextContains("new chat")
            assertEquals("unsent", assertIs<ChatAction.Send>(sent.single()).content.text)
            assertEquals("unsent", edits.last().text)
        }
}
