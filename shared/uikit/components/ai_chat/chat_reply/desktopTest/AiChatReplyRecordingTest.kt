@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*

class AiChatReplyRecordingTest {
    @Test fun hover() {
        val source = MessageReference("release", "Ready for review", "Agent")
        recordMotion("chat-reply", "hover", 376, 104, 44,
            content = {
                AuroraChatReply(source, Modifier.width(344.dp), onFollow = {}, onRemove = {})
            },
            measure = { captureInk("chat-reply") },
            keyframes = listOf(0, 8, 15, 23, 30, 38, 44),
        ) { frame ->
            when (frame) {
                2 -> onNodeWithTag("reply-follow").performMouseInput { moveTo(center) }
                15 -> onNodeWithTag("reply-remove").performMouseInput { moveTo(center) }
                20 -> onNodeWithTag("reply-remove").performMouseInput { press() }
                24 -> onNodeWithTag("reply-remove").performMouseInput { release() }
                31 -> onNodeWithTag("chat-reply").performMouseInput { moveTo(centerLeft - androidx.compose.ui.geometry.Offset(10f, 0f)) }
            }
        }
    }

    @Test fun cascade() {
        val state = AgentChatState("motion").also { it.editDraft(ChatDraft("Reply in progress")) }
        val source = MessageReference("source", "Ready for review", "Agent")
        recordMotion("chat-reply", "cascade", 384, 172, 48,
            content = { AuroraPromptComposer(state, {}, Modifier.width(352.dp)) },
            measure = { captureSize("chat-composer") },
            keyframes = listOf(0, 7, 15, 23, 32, 40, 48),
        ) { frame ->
            when (frame) {
                2, 19 -> runOnIdle { state.editDraft(state.draft.copy(replyTo = source)) }
                12, 32 -> runOnIdle { state.editDraft(state.draft.copy(replyTo = null)) }
            }
        }
    }
}
