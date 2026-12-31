@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatWorkStepRecordingTest {
    @Test fun showAndHideCalls() {
        val events = listOf(
            ToolEvent("read", "Settings.kt", WorkStatus.Completed, ToolKind.Read,
                content = listOf(ToolContent.Text("val port = 8080"))),
            ToolEvent("build", "gradle check", WorkStatus.Completed, ToolKind.Execute,
                content = listOf(ToolContent.Console("gradle check", "BUILD SUCCESSFUL"))),
        )
        recordMotion("work-step", "cascade", 376, 148, 50,
            content = {
                Box(Modifier.fillMaxSize().padding(12.dp)) {
                    AuroraWorkStep(WorkStep("check", S.ChatDemoStepOne.text, WorkStatus.Completed, events))
                }
            },
            measure = { captureSize("work-step-view") },
            keyframes = listOf(0, 8, 15, 24, 31, 41, 50),
        ) { frame ->
            val header = onNodeWithTag("step-check")
            when (frame) {
                1 -> header.performMouseInput { moveTo(center) }
                7, 25 -> header.performMouseInput { press() }
                9, 27 -> header.performMouseInput { release() }
                24 -> onNodeWithTag("tool-read").assertIsDisplayed()
                42 -> onRoot().performMouseInput { moveTo(topLeft) }
                50 -> onNodeWithTag("tool-read").assertDoesNotExist()
            }
        }
    }
}
