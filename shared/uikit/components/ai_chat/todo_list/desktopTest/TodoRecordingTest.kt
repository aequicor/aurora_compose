@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.mutableStateOf
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.Aurora
import kotlin.test.Test

class TodoRecordingTest {
    @Test
    fun complete() {
        val done = mutableStateOf(false)
        recordMotion("todo-list", "complete", 320, 134, 34, content = {
            TodoList("Aurora", listOf(TodoItem("task", "UI Kit", if (done.value) TodoStatus.Completed else TodoStatus.Pending)), collapseOnComplete = false)
        }, before = { done.value = false; mainClock.advanceTimeBy(700) }) { frame ->
            if (frame == 1) done.value = true
        }
    }
}
