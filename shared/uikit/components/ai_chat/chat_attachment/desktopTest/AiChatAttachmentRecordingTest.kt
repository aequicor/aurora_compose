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

class AiChatAttachmentRecordingTest {
    @Test
    fun cascade() {
        var failed by mutableStateOf(false)
        recordMotion("chat-attachment", "cascade", 376, 136, 32,
            content = {
                Box(Modifier.testTag("recorded-chat_attachment")) {
                    AuroraChatAttachment(
                        file = ChatFile("report", "report.md", "text/markdown", size = 8192,
                            error = if (failed) "The file could not be loaded" else null, retryAllowed = failed),
                        onOpen = {},
                        modifier = Modifier.width(344.dp),
                        onRetry = { failed = false },
                    )
                }
            }, measure = { captureSize("recorded-chat_attachment") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2) runOnIdle { failed = true }
            if (frame == 17) onNodeWithTag("retry-file-report").performClick()
        }
    }
}
