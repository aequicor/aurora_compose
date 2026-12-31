@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatThinkingRecordingTest {
    @Test fun finishStream() {
        var streaming by mutableStateOf(true)
        recordMotion(
            "thinking", "thinking-completion", 376, 104, 24,
            content = {
                Box(Modifier.fillMaxSize().padding(12.dp)) {
                    AuroraThinking(S.ThinkingDemoPlan.text, streaming = streaming)
                }
            },
            before = { runOnIdle { streaming = true } },
            keyframes = listOf(0, 6, 10, 13, 17, 24),
        ) { frame ->
            if (frame == 3) runOnUiThread { streaming = false }
        }
    }

    @Test fun expandAndCollapse() = recordMotion(
        "thinking", "cascade", 376, 216, 44,
        content = {
            Box(Modifier.fillMaxSize().padding(12.dp)) {
                AuroraThinking(S.ThinkingDemoPlan.text, Modifier.testTag("plan"))
            }
        },
        measure = { captureSize("plan") },
        keyframes = listOf(0, 6, 13, 22, 30, 37, 44),
    ) { frame ->
        val header = onNodeWithTag("tool-thinking")
        when (frame) {
            1 -> header.performMouseInput { moveTo(center) }
            6, 23 -> header.performMouseInput { press() }
            8, 25 -> header.performMouseInput { release() }
            22 -> onNodeWithTag("tool-output-thinking").assertIsDisplayed()
            38 -> onRoot().performMouseInput { moveTo(topLeft) }
            44 -> onNodeWithTag("tool-preview-thinking").assertIsDisplayed()
        }
    }
}
