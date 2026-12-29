package ru.aequicor.uikit.pages.todo_list

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TodoListDemo
import ru.aequicor.uikit.pages.motion.completion
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    spec = Specification(
        anatomy = Label("Заголовок, счётчик и строки задач.", "Header, counter and task rows."),
        variants = Label("Открытый и свёрнутый список.", "Expanded and collapsed."),
        states = Label("Ожидание, выполнение, завершение и отмена.", "Pending, in progress, completed and cancelled."),
        behavior = Label("Нажмите на заголовок, чтобы свернуть список. Повтор запускает пример заново.", "Press the header to collapse. Replay restarts the example."),
        accessibility = Label("Состояние задачи различимо по символу и подписи.", "Symbols and labels convey task state."),
        motion = completion,
        api = "title: String · items: List<TodoItem> · initiallyOpen: Boolean · collapseOnComplete: Boolean · maxHeight: Dp",
        tokens = listOf(Token.Surface, Token.Border, Token.Large, Token.Slow),
    ),
    thumbnail = { MiniPanel(tasks = true) },
    section = GallerySection.Composer,
    title = label(AuroraStrings.TodoList),
    description = label(AuroraStrings.TodoListDescription),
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
