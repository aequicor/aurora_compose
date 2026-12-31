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
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatHistoryRecordingTest {
    @Test fun finishThinkingInsideStep() {
        var streaming by mutableStateOf(true)
        recordMotion(
            "work-history", "thinking-completion", 376, 252, 24,
            content = {
                val thought = if (streaming) WorkStatus.Running else WorkStatus.Completed
                val stage = WorkStep("read", S.NotesFilters.text, WorkStatus.Running, listOf(
                    ToolEvent("read", "NotesList.tsx", WorkStatus.Completed, ToolKind.Read),
                    ToolEvent("thinking", S.ChatToolReason.text, thought, ToolKind.Think,
                        listOf(ToolContent.Markdown(S.ThinkingDemoPlan.text))),
                    ToolEvent("edit", "searchNotes.ts", WorkStatus.Waiting, ToolKind.Edit),
                ))
                AuroraWorkHistory(listOf(stage), Modifier.width(344.dp), expanded = true)
            },
            before = { runOnIdle { streaming = true } },
            keyframes = listOf(0, 6, 10, 13, 17, 24),
        ) { frame ->
            if (frame == 3) runOnUiThread { streaming = false }
        }
    }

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
            probeKey = "chat-history",
            measure = { captureSize("recorded-work_history") }, keyframes = listOf(0, 7, 16, 23, 32),
        ) { frame ->
            val header = onNodeWithTag("toggle-work-history")
            when (frame) {
                1, 16 -> header.performMouseInput { moveTo(center); press() }
                2, 17 -> header.performMouseInput { release() }
            }
        }
    }
}
