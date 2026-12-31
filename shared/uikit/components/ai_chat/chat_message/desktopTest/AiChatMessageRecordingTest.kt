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

class AiChatMessageRecordingTest {
    @Test
    fun cascade() {
        var expanded by mutableStateOf(false)
        recordMotion("chat-message", "cascade", 376, 220, 32,
            content = {
                val text = if (expanded) "The review is complete.\n\nThree files were updated. The selected tests passed."
                    else "The review is complete."
                AuroraChatMessage(AgentMessage("review", text, "14:07"), Modifier.width(344.dp).testTag("sample-message"))
            }, measure = { captureSize("sample-message") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2 || frame == 17) runOnIdle { expanded = !expanded }
        }
    }
}
