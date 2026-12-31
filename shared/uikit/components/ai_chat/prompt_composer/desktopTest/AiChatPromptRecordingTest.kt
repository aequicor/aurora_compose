@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.key.Key
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*

class AiChatPromptRecordingTest {
    @Test
    fun cascade() {
        val state = AgentChatState("recording").also { it.editDraft(ChatDraft("Review the changes.")) }
        val files = ChatFileAccess(pick = { emptyList() })
        recordMotion("prompt-composer", "cascade", 384, 160, 52,
            content = {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
                    AuroraPromptComposer(state, {}, services = ChatServices(files = files))
                }
            },
            before = { onNodeWithTag("chat-input").requestFocus() },
            measure = { captureSize("chat-composer") }, keyframes = listOf(0, 7, 23, 32, 52),
        ) { frame ->
            val input = onNodeWithTag("chat-input")
            if (frame == 2) {
                input.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Enter) } }
                input.performTextInput("Run the tests.")
            }
            if (frame == 27) input.performTextReplacement("Review the changes.")
        }
    }
}
