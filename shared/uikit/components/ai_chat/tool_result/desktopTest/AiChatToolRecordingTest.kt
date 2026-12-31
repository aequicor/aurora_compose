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

class AiChatToolRecordingTest {
    @Test
    fun cascade() {
        val event = ToolEvent("diff", "Settings.kt", WorkStatus.Completed,
            List(7) { "+ val retryCount${it + 1} = 3" }.joinToString("\n"), OutputKind.Diff, tool = ToolKind.Edit)
        var expanded by mutableStateOf(false)
        recordMotion("tool-result", "cascade", 376, 260, 32,
            content = { AuroraToolResult(event, Modifier.width(344.dp), expanded = expanded, onExpandedChange = { expanded = it }) },
            measure = { captureSize("tool-result") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2 || frame == 17) onNodeWithTag("tool-diff").performClick()
        }
    }
}
