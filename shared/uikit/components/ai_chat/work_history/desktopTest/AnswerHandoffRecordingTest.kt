@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.chat.ReplyStatus
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.pages.ai_chat.work_history.answerEntries
import ru.aequicor.uikit.pages.ai_chat.work_history.longAnswerEntries

class AnswerHandoffRecordingTest {
    @Test
    fun history() = capture(long = false)

    @Test
    fun longAnswer() = capture(long = true)

    private fun capture(long: Boolean) {
        var done by mutableStateOf(false)
        var take by mutableIntStateOf(0)
        // Ten full-height HiDPI samples fit the texture limit. Keep the real clock times.
        val keys = if (long) listOf(0, 1, 2, 4, 5, 6, 8, 9) else listOf(0, 4, 8, 12, 16, 20, 24, 29)
        recordMotion("work-history", if (long) "long-answer-handoff" else "answer-handoff",
            400, if (long) 984 else 306, keys.last(),
            probeKey = "chat-history", keyframes = keys,
            content = {
                key(take) {
                    Box(Modifier.fillMaxSize().padding(12.dp)) {
                        val status = if (done) ReplyStatus.Completed else ReplyStatus.Running
                        val entries = if (long) longAnswerEntries() else answerEntries()
                        AuroraAgentResponse(workMessage("answer", entries, status))
                    }
                }
            },
            before = {
                mainClock.autoAdvance = false
                runOnUiThread { done = false; take++ }
                mainClock.advanceTimeBy(1100)
            },
            measure = { mapOf("handoff" to if (done) 1f else 0f) },
        ) { frame ->
            if (frame == (if (long) 1 else 4)) runOnUiThread { done = true }
            if (long) mainClock.advanceTimeBy(32)
        }
    }
}
