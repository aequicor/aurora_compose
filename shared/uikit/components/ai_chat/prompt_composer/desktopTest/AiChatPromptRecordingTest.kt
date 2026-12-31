@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons

class AiChatPromptRecordingTest {
    @Test
    fun cascade() {
        val state = AgentChatState("recording").also { it.editDraft(ChatDraft("Review the changes.")) }
        recordMotion("prompt-composer", "cascade", 384, 222, 32,
            content = { AuroraPromptComposer(state, {}, Modifier.width(352.dp)) },
            measure = { captureSize("chat-composer") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2) runOnIdle {
                state.editDraft(ChatDraft("Review the changes.\nRun the focused tests.\nSummarize the checks."))
            }
            if (frame == 17) runOnIdle { state.editDraft(ChatDraft("Review the changes.")) }
        }
    }
}
