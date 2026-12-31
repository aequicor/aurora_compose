@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import kotlin.test.Test
import ru.aequicor.uikit.chat.*

class ReplyJumpRecordingTest {
    @Test fun followAndHighlight() {
        val source = MessageReference("target", "Check the **Android** build.", "Agent")
        val history = listOf(
            UserMessage("q", ChatDraft("What is left?"), "14:05"),
            AgentMessage("target", source.text, "14:06"),
            UserMessage("platforms", ChatDraft("Which devices?"), "14:07"),
            AgentMessage("devices", "Start with a narrow phone.", "14:08"),
            UserMessage("size", ChatDraft("320 dp?"), "14:09"),
            AgentMessage("confirm", "Yes, that will work.", "14:10"),
            UserMessage("sent", ChatDraft("I will run it now.", replyTo = source), "14:11"),
        )
        recordMotion("chat-reply", "reply-jump", 374, 222, 44, content = {
            val state = remember { AgentChatState(ChatSnapshot("storyboard", history,
                capabilities = ChatCapabilities(attachments = false))) }
            AuroraAgentChat(state, {}, Modifier.fillMaxSize())
        }, measure = {
            val scroll = onNodeWithTag("chat-feed").fetchSemanticsNode()
                .config[SemanticsProperties.VerticalScrollAxisRange].value()
            mapOf("travel" to scroll)
        }, keyframes = listOf(0, 3, 10, 18, 30, 34, 40, 44)) { frame ->
            when (frame) {
                1 -> onNodeWithTag("message-reply").performMouseInput { moveTo(center) }
                3 -> onNodeWithTag("message-reply").performMouseInput { press() }
                5 -> onNodeWithTag("message-reply").performMouseInput { release() }
                // Keep the actual elapsed time in the trace. One still frame
                // represents the reading interval without duplicating textures.
                34 -> mainClock.advanceTimeBy(1_128)
                in 35..44 -> mainClock.advanceTimeByFrame()
            }
        }
    }
}
