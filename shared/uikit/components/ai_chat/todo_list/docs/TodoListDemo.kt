package ru.aequicor.uikit.pages.ai_chat.todo_list

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.tokens.AuroraStrings as S

private enum class PlanState(val label: S) {
    Active(S.TodoListWorking), Complete(S.Done), Cancelled(S.TodoListCancelled), Empty(S.Empty)
}

@Composable
internal fun TodoListDemo() {
    var selected by rememberExampleValue("state", PlanState.Active)
    var label by rememberExampleValue<String?>("title", null)
    var open by rememberExampleValue("initiallyOpen", true)
    var automatic by rememberExampleValue("collapseOnComplete", true)
    var height by rememberExampleValue("maxHeight", 160)
    val title = label ?: S.Plan.text
    val frame = LocalMotionFrame.current
    val stage = if (frame != null) PlanState.Active else selected
    val items = if (stage == PlanState.Empty) emptyList() else listOf(
        TodoItem("inspect", S.Inspect.text,
            status = if (frame?.progress == 0f) TodoStatus.Pending else TodoStatus.Completed),
        TodoItem("verify", S.Verify.text,
            status = when (stage) {
                PlanState.Active -> TodoStatus.InProgress
                PlanState.Cancelled -> TodoStatus.Cancelled
                else -> TodoStatus.Completed
            },
            progress = if (stage == PlanState.Active) .6f else null,
            detail = if (stage == PlanState.Active) "60%" else null),
    )
    StatePreview(
        stage, PlanState.entries.map { it to it.label }, { selected = it },
        properties = {
            PropertyText("title", title) { label = it }
            PropertyToggle("initiallyOpen", open) { open = it }
            PropertyToggle("collapseOnComplete", automatic) { automatic = it }
            PropertyChoice("maxHeight", height, listOf(100, 160, 248).map { it to "$it dp" }) { height = it }
        },
        code = {
            val rows = if (items.isEmpty()) "emptyList()" else items.joinToString(
                separator = ",\n", prefix = "listOf(\n", postfix = ",\n    )",
            ) { task ->
                val progress = task.progress?.let { ", progress = ${it}f" }.orEmpty()
                val detail = task.detail?.let { ", detail = ${it.kotlinLiteral()}" }.orEmpty()
                "        TodoItem(${task.id.kotlinLiteral()}, ${task.title.kotlinLiteral()}, TodoStatus.${task.status}$progress$detail)"
            }
            """TodoList(
    title = ${title.kotlinLiteral()},
    items = $rows,
    initiallyOpen = $open,
    collapseOnComplete = $automatic,
    maxHeight = $height.dp,
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().heightIn(min = 208.dp)) {
            key(open) {
                TodoList(title, items, Modifier.fillMaxWidth().testTag("todo-example"),
                    initiallyOpen = open, collapseOnComplete = automatic, maxHeight = height.dp)
            }
        }
    }
}
