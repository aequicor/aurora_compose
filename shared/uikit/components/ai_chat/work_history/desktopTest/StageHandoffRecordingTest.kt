@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** Both players use the same revisions, but capture their own real layout. */
class StageHandoffRecordingTest {
    @Test fun history() = capture("work-history")
    @Test fun chat() = capture("agent-chat")

    private fun capture(id: String) {
        var revision by mutableIntStateOf(0)
        var take by mutableIntStateOf(0)
        var probe: MotionProbe? = null
        recordMotion(id, "stage-handoff", 408, 256, 39,
            keyframes = listOf(0, 4, 10, 15, 20, 25, 31, 39),
            content = {
                val current = LocalMotionProbe.current
                SideEffect { probe = current }
                key(take) {
                    val first = WorkEntry.Item(ToolEvent("layout", S.ChatToolReason.text, WorkStatus.Completed,
                        ToolKind.Think, listOf(ToolContent.Markdown(S.StreamingTextDemoB.text))), S.ChatThinkingLayout.text)
                    val second = WorkEntry.Item(ToolEvent("themes", S.ChatToolReason.text, WorkStatus.Completed,
                        ToolKind.Think, listOf(ToolContent.Markdown(S.StreamingTextDemoD.text))), S.ChatThinkingThemes.text)
                    val entries = buildList {
                        add(first)
                        if (revision >= 1) add(WorkEntry.Text("summary", S.ChatThinkingSummary.text))
                        if (revision >= 2) add(second)
                    }
                    val message = workMessage("story", entries, ReplyStatus.Running)
                    if (id == "work-history") {
                        Box(Modifier.fillMaxSize().padding(4.dp)) {
                            AuroraWorkHistoryWithAnswer(message, expanded = true)
                        }
                    } else {
                        val state = remember { AgentChatState(ChatSnapshot("story", listOf(message))) }
                        SideEffect { state.updatePresentation(messages = listOf(message)) }
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Aurora.colors.chatBackdrop,
                            slots = ChatSlots(readOnly = true, top = {}))
                    }
                }
            },
            before = {
                mainClock.autoAdvance = false
                runOnUiThread { revision = 0; take++ }
                mainClock.advanceTimeBy(1100)
            },
            measure = {
                runOnIdle {
                    val reader = checkNotNull(probe)
                    mapOf("nextStage" to (reader.read("next-stage")?.get("reveal") ?: 0f),
                        "pulse" to (reader.read("request-pulse")?.get("phase") ?: 0f))
                }
            },
        ) { frame ->
            if (frame == 3 || frame == 21) runOnUiThread { revision++ }
        }
    }
}
