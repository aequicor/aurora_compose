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

class AiChatCodeRecordingTest {
    @Test
    fun cascade() {
        var rejected = true
        recordMotion("chat-code", "cascade", 376, 192, 32,
            content = {
                AuroraChatCode(
                    "@@ -1 +1 @@\n-val retries = 2\n+val retries = 3",
                    modifier = Modifier.width(344.dp).testTag("code-sample"),
                    path = "src/config/Settings.kt",
                    language = "diff",
                    onCopy = { if (rejected) error("Clipboard unavailable") },
                )
            }, before = { rejected = true }, measure = { captureSize("code-sample") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 17) runOnIdle { rejected = false }
            if (frame == 2 || frame == 17) onNodeWithTag("copy-code").performClick()
        }
    }
}
