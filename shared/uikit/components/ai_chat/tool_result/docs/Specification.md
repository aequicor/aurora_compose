# Результат инструмента

`AuroraToolResult` показывает одну операцию агента с выводом, файлами или пояснением. Чтобы объединить несколько вызовов в этапы с итогами, используйте [AuroraWorkHistory](../../work_history/docs/Specification.md).

Вставьте примеры в `AuroraTheme`. Импорты первого примера подходят для всей статьи.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.AuroraToolResult

@Composable
fun CommandOutputExample() {
    AuroraToolResult(ToolEvent(
        "test", "Проверка проекта", WorkStatus.Completed,
        details = "12 тестов пройдено", command = "gradle check", tool = ToolKind.Command,
    ))
}
```

## Состав

- [Строка вызова](../../items/tool_call/docs/Specification.md) показывает операцию и её статус. Через неё пользователь открывает и закрывает подробности.
- [Размышление](../../items/thinking/docs/Specification.md) показывает поступающий текст рассуждения, а после завершения даёт открыть документ целиком.
- [Панель вывода](../../items/tool_output/docs/Specification.md) содержит команду, результат и вложения обычного вызова. Из её заголовка можно скопировать текст.

## TOOL-01. Вывод команды

Нажмите «Проверка проекта». Откроется панель с командой, выводом и кнопкой копирования. Закройте её повторным нажатием. [AuroraToolResult](../commonMain/AuroraToolResult.kt) сначала показывает обычный вызов свёрнутым. Изменение данных при прежнем `event.id` сохраняет локальный выбор. Для новой операции передайте новый идентификатор.

Уберите `details`. Команда останется в шапке, её можно скопировать. Затем уберите и `command`. [ToolEventRow](../commonMain/ToolEventRow.kt) позволит открыть пустой вызов, покажет пояснение и отключит копирование. [ToolEvent.disclosable](../../../../composer/agent-chat/commonMain/ChatUi.kt) исключает из этого правила пустые размышления и события с `subagentId`, если у них нет вывода, команды и файлов.

### Внешнее управление

```kotlin
@Composable
fun ControlledOutputExample() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent("read", "README.md", WorkStatus.Completed,
        details = "**Сборка** прошла.", kind = OutputKind.Markdown, tool = ToolKind.Read)
    Column {
        AuroraToolResult(event, expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}
```

Откройте строку вызова, затем нажмите соседнюю кнопку. Обе управляют одним значением. В [AuroraToolResult](../commonMain/AuroraToolResult.kt) нажатие на строку запрашивает обратное значение через `onExpandedChange`. При переданном `expanded` обновить состояние должен родитель. Без обработчика внешний режим остаётся неизменным. При `expanded = null` компонент сначала меняет локальное значение и затем уведомляет обработчик. Программное изменение `expanded` не вызывает обработчик повторно.

### Копирование и файлы

В первом примере нажмите кнопку копирования. [WorkCopyButton](../commonMain/ToolControls.kt) берёт непустой вывод, а при пустом или пробельном выводе — команду. При отсутствии обоих значений кнопка недоступна. [rememberMessageCopy](../../../../composer/agent-chat/commonMain/messages/MessageClipboard.kt) передаёт исходный текст и форматированное представление платформе. При успехе [copyFeedback](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) показывает галочку и объявляет результат на 1,8 с. При ошибке появляется уведомление. Другой вывод сбрасывает подтверждение.

```kotlin
@Composable
fun FileOutputExample() {
    val report = ChatFile("report", "tests.txt", "text/plain", bytes = "OK".encodeToByteArray())
    val event = ToolEvent("report-file", "Отчёт", WorkStatus.Completed,
        files = listOf(report), tool = ToolKind.File)
    AuroraToolResult(event, expanded = true)
}
```

Нажмите имя файла. Откроется просмотр вложения. Состав команд [карточки файла](../../chat_attachment/docs/Specification.md) зависит от `ChatServices.files`. Если доступен только файл, копирование текста самого вызова отключено. Для диаграмм в Markdown приложение может передать `ChatServices.diagrams`. Внешние действия, например `ChatAction.OpenLink`, получает `onAction`. [Автономный режим](../../../../composer/agent-chat/commonMain/ChatUi.kt) не загружает историю дочернего агента. Для перехода к его диалогу используйте [чат](../../../../composer/agent-chat/docs/Specification.md).

## TOOL-02. Изменения в файле

```kotlin
@Composable
fun FailedDiffExample() {
    val change = ToolEvent("edit", "Settings.kt", WorkStatus.Failed,
        details = "- val retries = 1\n+ val retries = 3", kind = OutputKind.Diff, tool = ToolKind.Edit)
    AuroraToolResult(change, expanded = true)
}
```

Включите монохромную палитру и переключите тему. Вызов с ошибкой сохраняет заметный статус даже без наведения. Удалённая строка отмечена минусом и красным, новая плюсом и зелёным. [codePreview и HighlightedCode](../../chat_code/commonMain/ChatCode.kt) дополнительно выделяют заголовки с `@`. Длинный код прокручивается горизонтально.

[ToolOutputBody](../../items/tool_output/commonMain/ToolOutput.kt) выбирает представление по `kind`. Сравните один и тот же фрагмент при разных значениях. `Text` показывает исходную строку с переносами, `Markdown` отображает разметку через [ReadDocument](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt), `Code` подсвечивает синтаксис, `Diff` различает изменения по началу строки. Тип действия `tool` отвечает за значок и подпись операции. Для чтения в заголовке результата отображается подпись файла.

## Размышление и поток

```kotlin
@Composable
fun ReasoningResultExample() {
    var running by remember { mutableStateOf(true) }
    val thought = ToolEvent(
        "review", "Проверяю условия",
        if (running) WorkStatus.Running else WorkStatus.Completed,
        details = "Проверяю лимит.\nУточняю задержку.\nСравниваю результаты.\nГотово.",
        tool = ToolKind.Reasoning,
    )
    Column {
        AuroraToolResult(thought)
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}
```

Для размышления в формате `Text` или `Markdown` без команды, файлов и дочернего агента [ToolEventRow](../commonMain/ToolEventRow.kt) выбирает [ThinkingItem](../../items/thinking/commonMain/AuroraThinking.kt). При `Running` функция `StreamingThought` передаёт даже начальную пустую строку в [AuroraStreamingText](../../streaming_text/commonMain/AuroraStreamingText.kt) с высотой до 180 dp. В этой ветви обычное раскрытие строки не применяется. Нажмите «Завершить». Для `Text` и `Markdown` появляется [ReasoningBody](../../items/thinking/commonMain/ReasoningBody.kt) с фрагментом до двух строк. Нажмите фрагмент или заголовок. Покажется полный текст, который можно выделить. Для сворачивания нажмите заголовок. Если есть команда, файлы или ссылка на дочернего агента, применяется обычная панель вывода. Для `Code` и `Diff` эта панель используется и во время выполнения, и после завершения.

## Ввод, размеры и Motion

[selectableDisclosure](../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) различает щелчок и выделение мышью. Перемещение дальше 2 dp отменяет переключение. В сенсорной раскладке применяется кнопка Aurora. Tab и Shift+Tab обходят доступные действия. На компьютере Enter, Enter цифрового блока и пробел переключают строку при отпускании. В открытой обычной панели доступна кнопка копирования, если есть что скопировать. Статус передаётся через описание состояния. Строка не перехватывает Escape и не запрашивает фокус после внешнего закрытия.

Контейнер заполняет доступную ширину. В стандартной теме внутри по 12 dp сбоку и 8 dp сверху и снизу. Минимальная высота обычной строки 24 dp на компьютере и 48 dp на сенсорном экране. [ToolLabels](../../items/tool_call/commonMain/ToolLabels.kt) оставляет место под самый длинный статус. Если ширины мало, скрывается тип операции, название переносится. Наведение или фокус клавиатуры освобождает место под статус и стрелку, затем проявляет их. [toolHover](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) отводит по 120 мс на каждую фазу и при уходе проходит их в обратном порядке.

- [WorkDetails](../../../../motion/motion/commonMain/chat/WorkSectionMotion.kt) меняет высоту и прозрачность панели за 220 мс. Обычная стрелка поворачивается за 120 мс. Повторное нажатие во время движения меняет направление текущей панели.
- У [reasoningProgress и reasoningViewport](../../../../motion/motion/commonMain/chat/ReasoningMotion.kt) и [workArrow](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) для размышлений общий прогресс на 220 мс. Поворот синхронен с движением края документа.
- Повторите пример под темой с `motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)`. Импортируйте `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Строка, стрелка и статус переходят к цели сразу.

## Проверки

[ToolResultTest](../desktopTest/ToolResultTest.kt) проверяет самостоятельный компонент на Desktop. `controlledOutputAndReasoningReverseWithoutMovingTheirTitles` измеряет промежуточные высоты и положение соседнего элемента на двух ширинах при прерывании. `newIdentityResetsLocalStateAndEmptyOutputExplainsItself` проверяет пустой результат и смену идентификатора. `monochromeDiffRetainsSemanticColorsAndCopiesTheSource` проверяет цвета строк в обеих темах и копирование исходника через тестовый буфер. [Примеры статьи](../desktopTest/ToolResultArticleExamples.kt) входят в компиляцию Desktop.

## Параметры

### [AuroraToolResult](../commonMain/AuroraToolResult.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `event` | `ToolEvent` | Да | — | Операция и результат |
| `modifier` | `Modifier` | Нет | `Modifier` | Контейнер вызова |
| `expanded` | `Boolean?` | Нет | `null` | Внешнее раскрытие, при null выбор локальный |
| `onExpandedChange` | `((Boolean) -> Unit)?` | Нет | `null` | Запрос нового состояния |
| `services` | `ChatServices` | Нет | `ChatServices()` | Файловые операции, просмотр и диаграммы |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Внешние действия содержимого |

### [ToolEvent](../../../../composer/agent-chat/commonMain/ChatModel.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Идентификатор вызова |
| `title` | `String` | Да | — | Название в строке |
| `status` | `WorkStatus` | Да | — | `Waiting`, `Running`, `Completed`, `Failed` или `Stopped` |
| `details` | `String` | Нет | `""` | Исходный вывод |
| `kind` | `OutputKind` | Нет | `OutputKind.Text` | `Text`, `Markdown`, `Code` или `Diff` |
| `command` | `String?` | Нет | `null` | Команда вместо названия в открытой панели |
| `files` | `List<ChatFile>` | Нет | `emptyList()` | Вложения результата |
| `subagentId` | `String?` | Нет | `null` | Идентификатор дочернего агента в полной переписке |
| `tool` | `ToolKind` | Нет | `ToolKind.Call` | `Call`, `File`, `Read`, `Edit`, `Delete`, `Move`, `Search`, `Reasoning` или `Command` |
