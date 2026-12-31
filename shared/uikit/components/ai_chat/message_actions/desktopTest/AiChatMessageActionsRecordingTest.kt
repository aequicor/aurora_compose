@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons

class AiChatMessageActionsRecordingTest {
    @Test
    fun open() {
        recordMotion("message-actions", "open", 376, 168, 32,
            content = {
                AuroraMessageActions(listOf(
                    MessageAction("Copy", AuroraIcons.Copy) {},
                    MessageAction("Save", AuroraIcons.Star) {},
                ), Modifier.testTag("preview-action"))
            }, measure = { captureInk() }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2) onNodeWithTag("preview-action").performClick()
            if (frame == 17) onNodeWithTag("chat-action-menu").performKeyInput { pressKey(Key.Escape) }
        }
    }
}
