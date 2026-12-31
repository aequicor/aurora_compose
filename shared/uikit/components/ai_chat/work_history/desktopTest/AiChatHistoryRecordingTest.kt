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

class AiChatHistoryRecordingTest {
    @Test
    fun cascade() {
        val steps = listOf(
            WorkStep("read", "Read project instructions", WorkStatus.Completed),
            WorkStep("check", "Inspect the working tree", WorkStatus.Completed),
            WorkStep("test", "Run focused tests", WorkStatus.Completed),
        )
        var expanded by mutableStateOf(false)
        recordMotion("work-history", "cascade", 376, 252, 32,
            content = {
                Box(Modifier.testTag("recorded-work_history")) {
                    AuroraWorkHistory(steps, Modifier.width(344.dp), expanded = expanded, onExpandedChange = { expanded = it })
                }
            },
            measure = { captureSize("recorded-work_history") }, keyframes = listOf(0, 7, 15, 23, 32),
        ) { frame ->
            if (frame == 2 || frame == 17) onNodeWithTag("toggle-work-history").performClick()
        }
    }
}
