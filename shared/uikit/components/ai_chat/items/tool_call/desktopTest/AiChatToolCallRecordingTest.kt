@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall
import ru.aequicor.uikit.theme.*

class AiChatToolCallRecordingTest {
    @Test fun statusAndArrow() {
        val call = ToolEvent("read", "Settings.kt", WorkStatus.Completed, kind = ToolKind.Read)
        for (palette in AuroraPalette.entries) {
            var expanded by mutableStateOf(false)
            recordMotion("tool-call", if (palette == AuroraPalette.Classic) "chat-tool" else "chat-tool-mono",
                376, 72, 64, probeKey = "chat-tool",
                content = {
                    val mode = if (Aurora.colors.isDark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                    AuroraTheme(mode, palette = palette) {
                        AuroraToolCall(call, expanded, { expanded = it }, Modifier.width(344.dp))
                    }
                },
                keyframes = listOf(0, 9, 18, 26, 31, 42, 52, 64),
            ) { frame ->
                val row = onNodeWithTag("tool-read")
                when (frame) {
                    1 -> row.performMouseInput { moveTo(Offset(width - 24f, center.y)) }
                    19, 33 -> row.performMouseInput { press() }
                    21, 35 -> row.performMouseInput { release() }
                    31 -> runOnIdle { check(expanded) }
                    46 -> onRoot().performMouseInput { moveTo(topLeft) }
                    64 -> runOnIdle { check(!expanded) }
                }
            }
        }
    }
}
