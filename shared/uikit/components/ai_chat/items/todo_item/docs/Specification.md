# Строка задачи

`AuroraTodoItem` показывает один пункт плана. Поместите строку под ответом агента, когда нужно показать один текущий шаг. Для сводки, счётчика и сворачивания нескольких пунктов используйте [TodoList](../../../todo_list/docs/Specification.md).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.TodoItem
import ru.aequicor.uikit.components.ai_chat.TodoStatus
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem

@Composable
fun ReadOnlyTaskRow() {
    AuroraTodoItem(TodoItem("build", "Собрать приложение"))
}
```

Убедитесь, что рядом с названием виден пунктирный круг. Щелчок не меняет статус. По умолчанию в [AuroraTodoItem](../commonMain/AuroraTodoItem.kt) нет обработчика нажатия. Tab проходит мимо строки. В [TodoList](../../../todo_list/commonMain/TodoList.kt) такие строки привязаны к `item.id`, а действие раскрытия принадлежит заголовку.

## TDI-01. Завершение и возврат к работе

```kotlin
@Composable
fun ToggleTaskRow() {
    var task by remember { mutableStateOf(TodoItem("test", "Запустить тесты")) }
    AuroraTodoItem(task, onClick = { current ->
        val done = current.status == TodoStatus.Completed
        task = current.copy(status = if (done) TodoStatus.Pending else TodoStatus.Completed)
    })
}
```

Нажмите строку или активируйте её клавишей Enter. Обработчик получает текущую задачу и в этом примере сам подменяет её копией с новым статусом. При следующем нажатии задача возвращается в ожидание. Если заменить тело обработчика на `{}`, активация остаётся доступной, а статус не меняется.

С обработчиком вся строка становится одной кнопкой. Tab и Shift+Tab перемещают фокус, Enter и пробел используют стандартную активацию [auroraClickable](../../../../../../../uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/primitives/AuroraIndication.kt). Наведение меняет фон через [hoverEffect](../../../../../effects/hover-effect/commonMain/HoverEffect.kt). При нажатии [surfacePress](../../../../../motion/motion/commonMain/press/Press.kt) слегка сжимает поверхность без изменения размеров в ряду, при отпускании возвращает её. Контур сохраняется. Компонент оставляет фокус на текущей цели.

[activationPassesTheCurrentTaskAndDoesNotToggleIt](../desktopTest/TodoItemTest.kt) на Desktop проверяет мышь, Enter и касание до и после внешней замены задачи. [listUsesThePassiveRow](../desktopTest/TodoItemTest.kt) проверяет, что в списке у пункта нет действия нажатия.

## TDI-02. Статус и доля выполнения

```kotlin
@Composable
fun TaskFractionRow() {
    var known by remember { mutableStateOf(true) }
    AuroraTodoItem(
        item = TodoItem("check", "Проверить сборку", TodoStatus.InProgress,
            progress = if (known) .7f else null,
            detail = if (known) "70%" else "Ожидаем оценку"),
        onClick = { known = !known },
    )
}
```

Нажмите строку, чтобы заменить известную долю неопределённым индикатором. Число в `detail` задаёт приложение. Если убрать эту подпись, индикатор останется. Само достижение `1f` не переводит задачу в завершённое состояние.

| [TodoStatus](../../../todo_list/commonMain/TodoItem.kt) | Результат |
| --- | --- |
| `Pending` | Пунктирный круг и обычное название. |
| `InProgress` | Дуга соответствует доле от нуля до единицы. Выход за границы ограничивается. При `null` и нечисловом или бесконечном значении показывается неопределённый прогресс. |
| `Completed` | Галочка на заливке успеха. Каждая строка названия зачёркивается по фактической длине текста. |
| `Cancelled` | Крестик на приглушённой заливке ошибки. Название остаётся без зачёркивания. |

[AuroraTodoItem](../commonMain/AuroraTodoItem.kt) сообщает локализованный статус через `stateDescription` и диапазон прогресса только при выполнении. [TodoStatusIcon](../../../todo_list/commonMain/TodoStatusIcon.kt) показывает один значок в области 20 dp. В обычной теме [MorphStatus, progressArc и strikeThrough](../../../../../motion/motion/commonMain/completion/Completion.kt) меняют значок и долю, вращают неопределённую дугу и проводят линию по названию. Если повторно переключить статус до окончания перехода, линия изменит направление. При нулевой длительности `Aurora.motion.normal` значок, размер и линия сразу переходят в итоговое состояние, неопределённая дуга не вращается.

## TDI-03. Длинное пояснение

```kotlin
@Composable
fun NarrowTaskRow() {
    AuroraTodoItem(
        TodoItem("device", "Проверить на устройстве", TodoStatus.Cancelled,
            detail = "Нет доступного устройства"),
        modifier = Modifier.width(240.dp),
    )
}
```

Проверьте, что обе подписи перенеслись и не перекрылись. Строка заполняет доступную ширину. В стандартной теме отступ по бокам 6 dp, сверху и снизу 4 dp. После значка остаётся зазор 10 dp. [limitDetailWidth](../commonMain/AuroraTodoItem.kt) отводит пояснению до 40 % ширины после вычета значка и промежутков. Отступ между подписями составляет 8 dp. Короткое пояснение занимает естественную ширину. Первые строки названия и пояснения выровнены по базовой линии. Значок остаётся у начала текста при переносе. При `detail = null` всё свободное место получает название.

Высота от 36 dp, у кнопки на сенсорном экране от 48 dp. Длинный текст увеличивает высоту в пределах ограничений родителя. [promptResize](../../../../../motion/motion/commonMain/chat/PromptMotion.kt) сглаживает изменение. Внешний отступ задаёт родитель. [readOnlyProgressAndLongDetail](../desktopTest/TodoItemTest.kt) проверяет на Desktop обе подписи на 320 dp, нулевые длительности, изменённый интервал темы и семантику прогресса. Сенсорная раскладка описана по коду. Примеры доступны также в [галерее](Examples.kt).

## Публичный API

[AuroraTodoItem(item, modifier, onClick)](../commonMain/AuroraTodoItem.kt) использует существующую модель [TodoItem](../../../todo_list/commonMain/TodoItem.kt). Её поля описаны в [спецификации списка](../../../todo_list/docs/Specification.md).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `item` | Текущая задача с названием, статусом, прогрессом и пояснением | `TodoItem` | Да | — |
| `modifier` | Ограничения и внешнее оформление | `Modifier` | Нет | `Modifier` |
| `onClick` | Получает текущую задачу при активации. При `null` строка доступна только для чтения | `((TodoItem) -> Unit)?` | Нет | `null` |
