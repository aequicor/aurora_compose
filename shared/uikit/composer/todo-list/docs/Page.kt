package ru.aequicor.uikit.pages.todo_list

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.todo.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TodoListDemo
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
    spec = Specification(
        anatomy = AuroraStrings.TodoAnatomy,
        variants = AuroraStrings.TodoVariants,
        states = AuroraStrings.TodoStates,
        behavior = AuroraStrings.TodoBehavior,
        accessibility = AuroraStrings.TodoAccessibility,
        motion = completion,
        api = listOf(
            ApiParameter("title: String", AuroraStrings.ApiTodoTitle),
            ApiParameter("items: List<TodoItem>", AuroraStrings.ApiTodoItems),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
            ApiParameter("initiallyOpen: Boolean = true", AuroraStrings.ApiInitiallyOpen),
            ApiParameter("collapseOnComplete: Boolean = true", AuroraStrings.ApiCollapseOnComplete),
            ApiParameter("maxHeight: Dp = 248.dp", AuroraStrings.ApiTodoMaxHeight),
        ),
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Slow),
    ),
    section = GallerySection.Composer,
    title = AuroraStrings.TodoList,
    keywords = "TodoList TodoItem TodoStatus",
    searchAliases = AuroraStrings.TodoKeywords,
    description = AuroraStrings.TodoListDescription,
    content = { TodoListDemo() },
    snippet = { snippet },
    stage = Stage.Chat,
)

private val snippet: String @Composable get() = """
        TodoList(
            title = "${AuroraStrings.Plan.text}",
            items = listOf(
                TodoItem(
                    id = "inspect",
                    title = "${AuroraStrings.Inspect.text}",
                    status = TodoStatus.InProgress,
                    progress = 0.25f,
                    detail = "25%",
                ),
                TodoItem(id = "tokens", title = "${AuroraStrings.Design.text}"),
                TodoItem(id = "build", title = "${AuroraStrings.Build.text}"),
                TodoItem(
                    id = "verify",
                    title = "${AuroraStrings.Verify.text}",
                    status = TodoStatus.Completed,
                ),
            ),
        )
    """.trimIndent()
