@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatToolOutputRecordingTest {
    @Test fun runningMarkdown() {
        for (palette in AuroraPalette.entries) {
            var updated by mutableStateOf(false)
            recordMotion("tool-output", if (palette == AuroraPalette.Classic) "streaming-text" else "streaming-text-mono",
                376, 168, 44,
                content = {
                    val mode = if (Aurora.colors.isDark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                    AuroraTheme(mode, palette = palette) {
                        val details = "**gradle check**" + if (updated) "\n\n" + S.AiToolOutputSampleText.text else ""
                        val event = ToolEvent("check", S.AiToolOutputSampleTitle.text, WorkStatus.Running,
                            ToolKind.Execute, listOf(ToolContent.Markdown(details)))
                        Box(Modifier.fillMaxSize().padding(14.dp)) {
                            Box(Modifier.testTag("report")) { AuroraToolOutput(event) }
                        }
                    }
                },
                before = { updated = false },
                measure = { captureSize("report") },
                keyframes = listOf(0, 6, 12, 19, 28, 44),
            ) { frame ->
                if (frame == 2) updated = true
            }
        }
    }
}
