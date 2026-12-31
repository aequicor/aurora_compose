package ru.aequicor.uikit.pages.ai_chat.items.todo_item

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.pages.motion.aiChatTodoItemMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T07:23:37.593844Z"),
    section = aiChatItems.section,
    group = aiChatItems,
    title = S.TodoItemTitle,
    codeName = "AuroraTodoItem",
    description = S.TodoItemDescription,
    searchAliases = S.TodoItemKeywords,
    content = { Example() },
    related = listOf("todo-list", "agent-chat"),
    preview = {
        Box(Modifier.widthIn(max = 288.dp).height(112.dp), contentAlignment = Alignment.Center) {
            TodoItemActionExample()
        }
    },
    spec = Specification(
        anatomy = S.TodoItemAnatomy,
        variants = S.TodoItemVariants,
        states = S.TodoStates,
        behavior = S.TodoItemBehavior,
        accessibility = S.TodoItemAccessibility,
        keyboard = S.TodoItemKeyboard,
        sizing = ComponentSizing(S.TodoItemWidth, S.TodoItemHeight, S.TodoItemPadding),
        motion = aiChatTodoItemMotion,
        usage = listOf(
            UsageTopic(S.TodoItemActionTitle, S.TodoItemActionGuide, UsageExamples.TodoItemActionExample),
            UsageTopic(S.TodoItemDetailTitle, S.TodoItemDetailGuide, UsageExamples.TodoItemDetailExample),
        ),
        requirements = listOf(
            WidgetRequirement("TDI-01", S.TodoItemActionTitle, S.TodoItemBehavior),
            WidgetRequirement("TDI-02", S.TodoItemDetailTitle, S.TodoItemAccessibility),
            WidgetRequirement("TDI-03", S.TodoItemLayout, S.TodoItemWidth),
        ),
        api = listOf(
            ApiParameter("item: TodoItem", S.TodoItemApiItem),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("onClick: ((TodoItem) → Unit)? = null", S.TodoItemApiClick),
        ),
        tokens = listOf(Token.Primary, Token.LabelText, Token.Caption, Token.Small, Token.Padding, Token.Fast, Token.Slow),
    ),
)

@Composable
private fun Example() {
    var status by rememberExampleValue("state", TodoStatus.InProgress)
    var progress by rememberExampleValue("progress", 40)
    var clickable by rememberExampleValue("onClick", true)
    var heading by rememberExampleValue<String?>("title", null)
    var note by rememberExampleValue<String?>("detail", null)
    val title = heading ?: S.Build.text
    val detail = note ?: S.Desktop.text
    val fraction = progress.takeIf { it >= 0 }?.div(100f)
    val unknown = S.TodoItemUnknown.text
    StatePreview(
        status,
        listOf(
            TodoStatus.Pending to S.ChatWaiting,
            TodoStatus.InProgress to S.TodoListWorking,
            TodoStatus.Completed to S.Done,
            TodoStatus.Cancelled to S.TodoListCancelled,
        ),
        { status = it },
        properties = {
            PropertyText("title", title) { heading = it }
            PropertyText("detail", detail) { note = it }
            PropertyChoice("progress", progress, listOf(-1, 0, 40, 70, 100).map {
                it to if (it < 0) unknown else "$it%"
            }) { progress = it; status = TodoStatus.InProgress }
            PropertyToggle("onClick", clickable) { clickable = it }
        },
        code = {
            val action = if (clickable) """{
        status = if (it.status == TodoStatus.Completed) TodoStatus.Pending else TodoStatus.Completed
    }""" else "null"
            """var status by remember { mutableStateOf(TodoStatus.${status.name}) }
AuroraTodoItem(
    item = TodoItem("build", ${title.kotlinLiteral()}, status,
        progress = ${fraction?.let { "${it}f" } ?: "null"},
        detail = ${detail.takeIf { it.isNotEmpty() }?.kotlinLiteral() ?: "null"}),
    onClick = $action,
)"""
        },
    ) {
        AuroraTodoItem(
            item = TodoItem("build", title, status, fraction, detail.takeIf { it.isNotEmpty() }),
            modifier = Modifier.widthIn(max = 436.dp),
            onClick = if (clickable) ({
                status = if (it.status == TodoStatus.Completed) TodoStatus.Pending else TodoStatus.Completed
            }) else null,
        )
    }
}
