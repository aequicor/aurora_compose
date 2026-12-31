@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.Box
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

class AiChatReferenceRecordingTest {
    @Test
    fun cascade() {
        val text = List(6) { "Review note ${it + 1}: check the updated settings." }.joinToString("\n")
        recordMotion("chat-reference", "cascade", 376, 232, 32,
            content = {
                Box(Modifier.testTag("recorded-chat_reference")) {
                    AuroraChatReference(MessageReference("review", text, "Agent"), Modifier.width(344.dp))
                }
            },
            measure = { captureSize("recorded-chat_reference") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2 || frame == 17) onNodeWithTag("quote-toggle").performClick()
        }
    }
}
