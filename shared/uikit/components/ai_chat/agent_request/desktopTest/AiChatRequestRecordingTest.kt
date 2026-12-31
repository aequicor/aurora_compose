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

class AiChatRequestRecordingTest {
    @Test
    fun cascade() {
        val key = RequestKey("agent", "report")
        val request = AgentRequest(key, listOf(
            ChatQuestion("format", "Choose a report format", listOf("Summary", "Detailed")),
            ChatQuestion("folder", "Add the project folder", description = "Enter the relative path to the folder containing your reports."),
        ))
        var queue by mutableStateOf(RequestQueue(pending = listOf(request)))
        recordMotion("agent-request", "cascade", 376, 240, 32,
            content = {
                Box(Modifier.testTag("recorded-agent_request")) {
                    AuroraAgentRequest(queue, { action ->
                        if (action is AgentRequestInteraction.Navigate) queue = queue.copy(step = action.step)
                    }, Modifier.width(344.dp))
                }
            }, measure = { captureSize("recorded-agent_request") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2) onNodeWithTag("question-next").performClick()
            if (frame == 17) onNodeWithTag("question-back").performClick()
        }
    }
}
