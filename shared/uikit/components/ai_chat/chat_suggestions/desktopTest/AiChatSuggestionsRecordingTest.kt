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

class AiChatSuggestionsRecordingTest {
    @Test
    fun hover() {
        val commands = listOf(
            CompletionItem("review", "/review", "Commands", CompletionAction.Custom("review")),
            CompletionItem("diff", "/diff", "Commands", CompletionAction.Custom("diff")),
        )
        recordMotion("chat-suggestions", "hover", 376, 164, 32,
            content = { AuroraChatSuggestions(commands, {}, Modifier.width(344.dp), selectedIndex = 1) },
            measure = { captureInk("suggestion-review") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2) onNodeWithTag("suggestion-review").performMouseInput { moveTo(center) }
            if (frame == 17) onRoot().performMouseInput { moveTo(topLeft) }
        }
    }
}
