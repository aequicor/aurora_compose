@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*

class AiChatToolRecordingTest {
    @Test
    fun cascade() {
        val event = ToolEvent("diff", "Settings.kt", WorkStatus.Completed,
            ToolKind.Edit, listOf(ToolContent.Diff(List(7) { "+ val retryCount${it + 1} = 3" }.joinToString("\n"))))
        var expanded by mutableStateOf(false)
        recordMotion("tool-result", "cascade", 376, 260, 32,
            content = {
                LazyColumn(Modifier.width(344.dp).heightIn(max = 260.dp).testTag("tool-result")) {
                    auroraToolResult(event, expanded = expanded, onExpandedChange = { expanded = it })
                }
            },
            measure = { captureSize("tool-result") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2 || frame == 17) onNodeWithTag("tool-diff").performClick()
        }
    }
}
