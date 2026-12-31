package ru.aequicor.uikit.pages.ai_chat.todo_list

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.pages.motion.completion
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
private fun TodoPreview() {
    TodoList(
        title = AuroraStrings.TodoList.text,
        items = listOf(
            TodoItem("verify", AuroraStrings.Verify.text, TodoStatus.Completed),
            TodoItem("deploy", AuroraStrings.Deploy.text),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

internal val page = Page(
    preview = { TodoPreview() },
    expandedPreview = { TodoPreview() },
    codeName = "TodoList",
    includes = listOf("todo-item"),
    related = listOf("agent-chat", "animated-collapsing-items"),
    spec = Specification(
        keyboard = AuroraStrings.TodoKeyboard,
        sizing = ComponentSizing(AuroraStrings.TodoLayoutWidth, AuroraStrings.TodoLayoutHeight, AuroraStrings.TodoLayoutPadding),
        requirements = listOf(
            WidgetRequirement("TODO-01", AuroraStrings.TodoProgressCheck, AuroraStrings.TodoProgressExpectation),
            WidgetRequirement("TODO-02", AuroraStrings.TodoCollapseCheck, AuroraStrings.TodoCollapseExpectation),
        ),
        parts = listOf(
            ApiOverload("TodoItem", listOf(
                ApiParameter("id: TodoId", AuroraStrings.TodoApiId),
                ApiParameter("title: String", AuroraStrings.TodoApiItemTitle),
                ApiParameter("status: TodoStatus = TodoStatus.Pending", AuroraStrings.TodoApiStatus),
                ApiParameter("progress: Float? = null", AuroraStrings.TodoApiProgress),
                ApiParameter("detail: String? = null", AuroraStrings.TodoApiDetail),
            )),
            ApiOverload("TodoStatusIcon", listOf(
                ApiParameter("status: TodoStatus", AuroraStrings.TodoApiStatus),
                ApiParameter("progress: Float?", AuroraStrings.TodoApiProgress),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            )),
        ),
        anatomy = AuroraStrings.TodoAnatomy,
        variants = AuroraStrings.TodoVariants,
        states = AuroraStrings.TodoStates,
        behavior = AuroraStrings.TodoBehavior,
        accessibility = AuroraStrings.TodoAccessibility,
        motion = completion,
        usage = listOf(
            UsageTopic(AuroraStrings.TodoListStatusHeading, AuroraStrings.TodoListStatusGuide, UsageExamples.TodoStatusExample),
            UsageTopic(AuroraStrings.TodoListCancelHeading, AuroraStrings.TodoListCancelGuide, UsageExamples.TodoCancelExample),
        ),
        api = listOf(
            ApiParameter("title: String", AuroraStrings.ApiTodoTitle),
            ApiParameter("items: List<TodoItem>", AuroraStrings.ApiTodoItems),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("initiallyOpen: Boolean = true", AuroraStrings.ApiInitiallyOpen),
            ApiParameter("collapseOnComplete: Boolean = true", AuroraStrings.ApiCollapseOnComplete),
            ApiParameter("maxHeight: Dp = 248.dp", AuroraStrings.ApiTodoMaxHeight),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Slow),
    ),
    section = aiChat.section,
    group = aiChat,
    addedAt = kotlin.time.Instant.parse("2026-12-28T15:22:00Z"),
    title = AuroraStrings.TodoList,
    keywords = "TodoList TodoItem TodoStatus",
    searchAliases = AuroraStrings.TodoKeywords,
    description = AuroraStrings.TodoListDescription,
    content = { TodoListDemo() },
    stage = Stage.Component,
)
