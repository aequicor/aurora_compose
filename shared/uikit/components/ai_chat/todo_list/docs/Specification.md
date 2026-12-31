# Список задач агента

[TodoList](../commonMain/TodoList.kt) показывает прогресс одного плана, когда полный журнал вызовов не требуется. Родитель передаёт неизменяемые снимки задач в нужном порядке. Заголовок управляет раскрытием внутри списка.

## Один пункт

Вызовите `TodoExample()` внутри `AuroraTheme`. Нажмите «План» для сворачивания и ещё раз для открытия. У нескольких строк ключи `TodoId` должны различаться. Это имя типа `String`, объявленное в [TodoItem.kt](../commonMain/TodoItem.kt).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun TodoExample() {
    TodoList("План", listOf(TodoItem("review", "Проверить результат")))
}
```

## Состав

[Строка задачи](../../items/todo_item/docs/Specification.md) объединяет индикатор статуса, название и пояснение. В списке она только отображает данные из `items`.

## Автоматическое завершение

Оставьте импорты первого примера. Выведите `TodoProgressExample()`. «Завершить» меняет данные второй задачи во внешнем состоянии. «Вернуть в работу» добавляет незавершённое дело в ранее законченный план.

```kotlin
@Composable
fun TodoProgressExample() {
    var done by remember { mutableStateOf(false) }
    val status = if (done) TodoStatus.Completed else TodoStatus.InProgress
    Column {
        AuroraButton(if (done) "Вернуть в работу" else "Завершить", { done = !done })
        TodoList(
            title = "Публикация",
            items = listOf(
                TodoItem("draft", "Подготовить текст", TodoStatus.Completed),
                TodoItem("send", "Проверить ссылки", status, progress = 0.5f),
            ),
            collapseOnComplete = true,
            maxHeight = 152.dp,
        )
    }
}
```

**TODO-01.** В [TodoList](../commonMain/TodoList.kt) учитывается только `TodoStatus.Completed`. Поменяйте статус второго пункта на `Cancelled` и убедитесь, что отмена не прибавляет выполненную задачу. Значок и подпись меняются независимо от исходного порядка. В [AuroraTodoItem](../../items/todo_item/commonMain/AuroraTodoItem.kt) подробность выведена справа от названия.

**TODO-02.** С непустым списком и `collapseOnComplete = true` последняя выполненная задача закрывает список. При возвращении незавершённой задачи автоматически закрытый список открывается. Если пользователь сам закрыл список, обновление неполного плана сохраняет его выбор. Поменяйте `collapseOnComplete` на `false`, чтобы завершение не закрывало список. [WidgetArticleTest.aManuallyClosedTodoStaysClosedWhileTheAutomaticOneReopens](../../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop проверяет оба пути. Для проверки ручного выбора откройте и снова закройте выполненный список заголовком, затем нажмите «Вернуть в работу». Список останется закрытым.

## Пустой список

В том же файле вызовите `TodoEmptyExample()` и нажмите заголовок. Видно сообщение о пустом списке. Условие «все выполнены» требует хотя бы одной строки. `initiallyOpen` используется при первом создании локального состояния.

```kotlin
@Composable
fun TodoEmptyExample() {
    TodoList("Входящие", emptyList(), initiallyOpen = false)
}
```

## Отдельная индикация статуса

Вызовите `TodoIconExample()` из того же файла. Первый индикатор отображает неопределённый прогресс, второй получает долю 0,7, третий показывает отмену. При отдельном использовании добавьте доступную подпись рядом с индикатором. [TodoStatusIcon](../commonMain/TodoStatusIcon.kt) принимает обязательный параметр `progress`, в том числе явный `null`.

```kotlin
@Composable
fun TodoIconExample() {
    Column {
        TodoStatusIcon(TodoStatus.InProgress, null)
        TodoStatusIcon(TodoStatus.InProgress, 0.7f)
        TodoStatusIcon(TodoStatus.Cancelled, null)
    }
}
```

## Управление и размеры

На [TodoListHeader](../commonMain/TodoListHeader.kt) доступны клик и касание. Переведите фокус на заголовок клавишей Tab. Enter и пробел меняют раскрытие. У строк нет действий отметки выполнения. Статусы приходят от владельца списка. В [песочнице](Page.kt) повтор запускает локальный пример. Заголовок со счётчиком остаётся видимым, область строк прокручивается при превышении `maxHeight`. Высота каждой строки от 36 dp, внутренние отступы заголовка 14 dp по горизонтали и 12 dp по вертикали. Список имеет отступы 8 dp по сторонам и снизу.

[WidgetArticleTest.theOtherArticlesRenderTheirPublishedExamples](../../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop раскрывает пустое состояние и отображает начальный список и значки. Переходы завершения записывает [TodoRecordingTest.complete](../desktopTest/TodoRecordingTest.kt). [Код примеров](../desktopTest/TodoListArticleExamples.kt) использует публичный API.

## Публичный API

### Значения перечислений

`TodoStatus` — `Pending`, `InProgress`, `Completed`, `Cancelled`. [TodoItem.kt, строка 5](../commonMain/TodoItem.kt#L5).

#### `@Composable fun TodoList(title: String, items: List<TodoItem>, modifier: Modifier, initiallyOpen: Boolean, collapseOnComplete: Boolean, maxHeight: Dp): Unit`

[TodoList.kt, строка 33](../commonMain/TodoList.kt#L33).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `title` | Заголовок над списком задач. | `String` | Да | — |
| `items` | Задачи и их текущие статусы в порядке отображения. | `List<TodoItem>` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
| `initiallyOpen` | Раскрывает список при первом показе. | `Boolean` | Нет | `true` |
| `collapseOnComplete` | Сворачивает список после выполнения всех задач. | `Boolean` | Нет | `true` |
| `maxHeight` | Ограничивает высоту прокручиваемого списка задач. | `Dp` | Нет | `248.dp` |

#### `TodoItem(id: TodoId, title: String, status: TodoStatus, progress: Float?, detail: String?)`

[TodoItem.kt, строка 12](../commonMain/TodoItem.kt#L12).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый ключ строки. | `TodoId` | Да | — |
| `title` | Название задачи в строке. | `String` | Да | — |
| `status` | Текущее состояние строки. | `TodoStatus` | Нет | `TodoStatus.Pending` |
| `progress` | Доля выполнения от 0 до 1, если известна. | `Float?` | Нет | `null` |
| `detail` | Краткое пояснение справа от названия. | `String?` | Нет | `null` |

#### `@Composable fun TodoStatusIcon(status: TodoStatus, progress: Float?, modifier: Modifier): Unit`

[TodoStatusIcon.kt, строка 27](../commonMain/TodoStatusIcon.kt#L27).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `status` | Текущее состояние строки. | `TodoStatus` | Да | — |
| `progress` | Доля выполнения от 0 до 1, если известна. | `Float?` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
