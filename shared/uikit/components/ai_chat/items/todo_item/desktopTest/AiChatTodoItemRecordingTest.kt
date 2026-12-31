@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import ru.aequicor.uikit.components.ai_chat.TodoItem
import ru.aequicor.uikit.components.ai_chat.TodoStatus
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AiChatTodoItemRecordingTest {
    @Test fun hoverAndComplete() {
        var probe: MotionProbe? = null
        val content: @Composable () -> Unit = {
            probe = LocalMotionProbe.current
            var status by remember { mutableStateOf(TodoStatus.Pending) }
            AuroraTodoItem(TodoItem("check", S.Verify.text, status), Modifier.width(272.dp)) {
                status = TodoStatus.Completed
            }
        }
        recordChatHover("todo-item", "todo-item-check", content)
        recordMotion("todo-item", "complete", 304, 88, 40, content,
            probeKey = "todo-list", keyframes = listOf(0, 7, 12, 17, 24, 40),
            measure = { runOnIdle { checkNotNull(probe?.read("press")) } },
        ) { frame ->
            val task = onNodeWithTag("todo-item-check")
            when (frame) {
                1 -> task.performMouseInput { moveTo(center); press() }
                8 -> task.performMouseInput { release() }
                40 -> runOnIdle { check(probe?.read("todo-list")?.get("strike") == 1f) }
            }
        }
    }
}
