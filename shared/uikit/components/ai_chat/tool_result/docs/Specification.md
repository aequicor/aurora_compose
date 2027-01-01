# Действие агента в чате

[LazyListScope.auroraToolResult](../commonMain/AuroraToolResult.kt) добавляет в ленту заголовок действия и его результат. Поставьте вызов прямо в блок `LazyColumn`. Список создаёт экран. Для каждого вызова на одном экране выберите уникальный `event.id`. Импорты первого примера подходят ко всем примерам статьи.

В [живом примере](Page.kt) выберите `kind`, затем `status`. Вариант `search` показывает путь и строку каждого совпадения, `move` — исходный и новый пути, `fetch` — ссылку и полученный текст. Отключите `content`, чтобы увидеть действие без результата. Переключатель `content` относится только к примеру. В API это список блоков.

## TOOL-01. Вывод команды

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.auroraToolResult

@Composable
fun CommandOutputExample() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent(
        "test", "Проверка проекта", WorkStatus.Completed, ToolKind.Execute,
        listOf(ToolContent.Console("gradle check", "12 тестов пройдено", "/project", 0)),
    )
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        auroraToolResult(event, open, { open = it })
    }
}
```

Нажмите заголовок. В строке вызова видна первая непустая строка команды. В шапке результата видна полная команда со всеми аргументами без рабочего каталога. Длинные строки переносятся по ширине. В строке вызова текст команды не выделяется. В раскрытой шапке выделите нужный фрагмент команды и скопируйте его с клавиатуры. Под разделителем видны 12 пройденных тестов и код возврата 0. Кнопка копирования берёт только вывод. Если он пуст, она копирует команду. Уберите код возврата и проверьте, что он не выводится. Если команда ещё работает, обновляйте тот же блок и сохраняйте идентификатор события. Компонент показывает переданные данные и не запускает команду.

[ToolPanel](../commonMain/AuroraToolResult.kt) раскрывает первый фрагмент через [WorkDetails](../../../../motion/motion/commonMain/chat/WorkSectionMotion.kt). Дальнейшие фрагменты и блоки занимают отдельные элементы в общей ленте. Высота 360 dp относится к окну списка в примере. Результат не обрезается по высоте. В чате при раскрытии команды заголовок сохраняет положение, а начало журнала появляется под ним. При завершении ответа агента история автоматически сворачивается.

## Управление раскрытием и смена режима

```kotlin
@Composable
fun ControlledOutputExample() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent("mode", "Планирование → Выполнение", WorkStatus.Completed,
        ToolKind.SwitchMode, listOf(ToolContent.Markdown("Выбран режим **Выполнение**.")))
    Column {
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            auroraToolResult(event, open, { open = it })
        }
    }
}
```

Нажмите «Показать», затем заголовок. Оба действия меняют одну переменную. Заголовок передаёт `!expanded` в обработчик. Если передать `{}`, состояние не изменится. Программное изменение `expanded` не отправляет повторный запрос. Владелец хранит выбор и при прокрутке за пределы экрана. Если режим неизвестен, передайте только исходное название операции. Открытие описания режима не меняет настройки сессии.

## Смешанный результат и файлы

```kotlin
@Composable
fun FileOutputExample() {
    var open by remember { mutableStateOf(true) }
    val file = ChatFile("report", "tests.txt", "text/plain", bytes = "OK".encodeToByteArray())
    val event = ToolEvent("report-file", "Отчёт", WorkStatus.Completed, ToolKind.Other, listOf(
        ToolContent.Markdown("**Проверка завершена**"),
        ToolContent.File(file),
        ToolContent.Text("Ошибок нет."),
    ))
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        auroraToolResult(event, open, { open = it })
    }
}
```

Три блока следуют друг за другом в порядке `content`. Щёлкните имя файла, чтобы открыть просмотр. Для рисунка замените вторую запись на `ToolContent.Image(picture)`, где `picture` — `ChatFile` с изображением в `bytes` или `preview`. В живом [примере](Page.kt) это вариант `other`. В нём между пояснением и итогом виден график. Файловые операции зависят от `ChatServices.files`, для диаграмм используется `ChatServices.diagrams`. Внешние действия, включая `ChatAction.OpenLink`, передаются в `onAction`.

Блоки одного формата могут повторяться. [WorkCopyButton](../commonMain/ToolControls.kt) копирует весь выбранный текстовый блок, включая строки за пределами экрана. Копирование текста у файла или изображения отключено. Используйте меню вложения. Если у обычного действия пустой список, при раскрытии появляется пояснение. При отсутствии вывода у действия дочернего агента раскрытие недоступно. Переход в его историю доступен в [чате](../../../../composer/agent-chat/docs/Specification.md).

## TOOL-02. Изменения в файле

```kotlin
@Composable
fun FailedDiffExample() {
    var open by remember { mutableStateOf(true) }
    val change = ToolEvent("edit", "Settings.kt", WorkStatus.Failed, ToolKind.Edit,
        listOf(ToolContent.Diff("- val retries = 1\n+ val retries = 3", "Settings.kt")))
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        auroraToolResult(change, open, { open = it })
    }
}
```

Наведите указатель на строку или перейдите к ней клавишей Tab. Справа появятся статус и стрелка. Включите монохромную палитру и переключите тему. Удалённая строка отмечена минусом и красным, новая плюсом и зелёным. [ToolFileHeader](../../items/tool_output/commonMain/ToolFileHeader.kt) показывает путь к файлу обычным текстом, два счётчика и пять квадратов. Две добавленные строки и одна удалённая дают три зелёных квадрата и два красных. При наличии обоих видов изменений каждый остаётся виден хотя бы в одном квадрате. Если изменений нет, все пять квадратов нейтральные.

[ToolDiff](../../../../composer/agent-chat/commonMain/ToolDiff.kt) пропускает служебные заголовки старого и нового файлов. [ToolPatch](../../items/tool_output/commonMain/ToolPatch.kt) показывает старые и новые номера строк при наличии координат в заголовке фрагмента. Более насыщенная заливка показывает изменённые символы внутри пары строк. Вставка видна в новой строке, удаление в старой, замена в обеих. Кнопка справа от текста копирует исходный diff без номеров и служебной HTML-разметки. Подход к пропорциям и оформлению строк основан на [примере File Diff в beUI](https://beui.dev/components/agents/file-diff).

## Чтение и выделение пути

В `read` и `edit` путь отображается обычным текстом без подчёркивания. Дважды щёлкните по слову, чтобы выделить его. Третий щелчок выделяет весь путь вместе с каталогами и расширением. Нажмите Ctrl+C или Cmd+C, чтобы скопировать выделение. Чтобы скопировать часть, протяните мышью по нужным символам. Щелчок по пути не вызывает `ChatAction.OpenLink`. На Desktop [doubleClickSelectsWordAndThirdClickSelectsEntirePath и readPathIsSelectableWithoutOpeningIt](../../items/tool_output/desktopTest/ToolFileHeaderTest.kt) проверяют выделение и содержимое буфера.

Ту же панель для одного файла без раскрываемой строки показывает [AuroraChatCode](../../chat_code/docs/Specification.md).

Путь можно задать в `path` у `Code`, `Markdown`, `Text` и `Diff`. Если он отсутствует, для первого блока используется название действия без префикса операции. Для патча приоритет имеет путь из его заголовка. Вложение использует данные `ChatFile`. Заголовок действия и содержимое не получают повторной подписи операции. Полный путь может повторяться для выделения и копирования.

## Две строки анализа

```kotlin
@Composable
fun ReasoningResultExample() {
    var open by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(true) }
    val thought = ToolEvent(
        "review", "Проверяю условия",
        if (running) WorkStatus.Running else WorkStatus.Completed,
        ToolKind.Think,
        listOf(ToolContent.Text("Проверяю лимит.\nУточняю задержку.\nСравниваю результаты.\nГотово.")),
    )
    Column {
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            auroraToolResult(thought, open, { open = it })
        }
    }
}
```

У `think` заголовок «Размышления» виден один раз. При раскрытии под ним отображается [потоковый текст](../../streaming_text/docs/Specification.md) без второй шапки.

[LazyThinkingPreview](../../items/thinking/commonMain/LazyThinkingPreview.kt) показывает две последние непустые строки во время передачи и две первые после завершения с учётом переносов по ширине. Нажмите заголовок или превью, чтобы прочитать весь текст. Новые фрагменты продолжат появляться в открытом документе. Для сворачивания нажмите заголовок. При наведении на `think` видна только стрелка. Пустой анализ не открывается.

## Как передавать результаты разных действий

В [демонстрации](Page.kt) поменяйте `kind`, оставив действие раскрытым. Затем отключите `content` и смените `status`. В приложении набор блоков передаёт вызывающая сторона. Один и тот же тип действия допускает разные результаты.

| Действие | Что передать |
|---|---|
| `read` | Для кода укажите путь в заголовке и передайте `Code` с языком. Для изображения передайте `Image`. |
| `edit` | Для каждого изменённого файла добавьте `Diff` с полным путём. Для пояснений между изменениями используйте `Markdown`. |
| `delete` | Укажите удаляемый объект и передайте фактический ответ. Пустой результат не означает успех. |
| `move` | Покажите старый и новый пути со стрелкой, только если источник указал направление. Для списка путей без ролей сохраните исходное название операции. |
| `search` | Поместите запрос в заголовок, совпадения с номерами строк в `Code`, ссылки на найденные материалы в `Markdown`. |
| `execute` | Команду и её вывод удобно передать одним блоком `Console`. Неизвестный код завершения оставьте равным `null`. |
| `think` | Передайте отображаемый текст в `Text` или `Markdown`. Превью формируется из этих же данных. |
| `fetch` | Укажите известный адрес или название ресурса. Сохраните порядок ссылок, изображений и текста. |
| `switch_mode` | Укажите известный переход и результат запроса. Если переход отклонён, передайте причину отказа. |
| `other` | Используйте имя вызова и полученные блоки. Имя инструмента само по себе не меняет формат результата. |

## Состав и ввод

- [Строка вызова](../../items/tool_call/docs/Specification.md) содержит круглый маркер состояния, иконку действия и однострочный заголовок. Переполненный текст плавно затухает к концу строки. У обычных действий статус и стрелка появляются при наведении или клавиатурном фокусе.
- [Размышление](../../items/thinking/docs/Specification.md) даёт подзаголовок для анализа. Текст поступает из содержимого события.
- [Панель вывода](../../items/tool_output/docs/Specification.md) рисует фрагменты, кнопки копирования и вложения. В полном чате доступно сворачивание результата из контекстного меню фрагмента.

Перейдите клавишей Tab на заголовок и нажмите Enter или пробел. Следующий Tab переводит фокус к доступному действию. Shift+Tab возвращает его. [selectableDisclosure](../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) отличает выделение текста от щелчка. Нажатие не усиливает контур. На сенсорном экране используйте касание заголовка. Высота строки от 24 dp на компьютере и 48 dp в сенсорной раскладке.

## Размер и прокрутка

В `LazyColumn` вызов `auroraToolResult` добавляет заголовок, место для перехода и фрагменты раскрытых блоков. Владелец списка задаёт высоту окна просмотра. Не помещайте вызов внутрь `item { … }`. [ToolSlices](../../../../composer/agent-chat/commonMain/ToolSlices.kt) хранит смещения текста, а отдельные строки для отрисовки создаются по мере прокрутки. Кнопка копирования использует исходный блок целиком.

В [ленте чата](../../../../composer/agent-chat/commonMain/LazyTranscript.kt) короткая сводка может занимать один элемент списка для плавного перехода к ответу. Для больших результатов и изображений лента выделяет отдельные элементы. Полный журнал доступен в пределах данных, переданных приложением. Если источник сократил вывод до отправки события, компонент не сможет восстановить пропущенные строки.

## TOOL-03. Длинный результат с подписью

Передайте `auroraToolResult` чтение файла с подписью и содержимым на несколько экранов. Разверните вызов, прокрутите к концу и вернитесь вверх. [Панель](../../items/tool_output/docs/Specification.md) показывает одну подпись и одну кнопку копирования в первой части. Внутренние фрагменты сохраняют непрерывные боковые границы. Кнопка копирует весь исходный текст, даже если в окне видна только часть строк.

Для прежних данных `Read` с отдельным именем файла источник текста остаётся вторым блоком. При переходе по цитате лента ищет фрагмент по его исходному смещению. Две независимые записи с текстом сохраняют собственные действия. Сверьте [проверку длинной истории](../../../../composer/agent-chat/desktopTest/ToolTranscriptTest.kt) и [проверку подписи](../../items/tool_output/desktopTest/ToolOutputTest.kt).

## Проверки

[ToolFileHeaderTest](../../items/tool_output/desktopTest/ToolFileHeaderTest.kt) проверяет счётчики, клики, выделение пути и отсутствие дублирования. [MessageSourceClipboardTest](../../../../composer/agent-chat/desktopTest/MessageSourceClipboardTest.kt) проверяет точное копирование исходного текста с настоящим тегом `</html>`.

В [ToolResultTest](../desktopTest/ToolResultTest.kt) Desktop-сценарий `controlledOutputAndReasoningReverseWithoutMovingTheirTitles` измеряет положение заголовка и промежуточную высоту при прерывании движения. `ownerCanResetExpansionByIdAndEmptyOutputExplainsItself` проверяет смену идентификатора и пустой вывод. `monochromeDiffRetainsSemanticColorsAndCopiesTheSource` проверяет палитру и исходный текст в буфере. `consoleCopiesOffscreenTextAndKeepsHeadingWhenOpened` проверяет прокрутку и копирование всего лога. `mixedBlocksStayOrderedAndModeChangeHasItsOwnResult` сверяет порядок и вывод смены режима. [Примеры статьи](../desktopTest/ToolResultArticleExamples.kt) входят в компиляцию Desktop.

В [ToolResultVisualTest](../desktopTest/ToolResultVisualTest.kt) проверяются все десять типов в двух темах. Раскройте одновременно правку и команду. Закрытие правки сохраняет вывод команды.

[ToolResultLoadTest](../../../../composer/agent-chat/desktopTest/ToolResultLoadTest.kt) сравнивает журнал из 100 и 100 000 строк. Проверка измеряет число элементов, которые Compose создаёт, измеряет и размещает за кадр. Время включает работу тестового стенда. [ToolTranscriptTest](../../../../composer/agent-chat/desktopTest/ToolTranscriptTest.kt) открывает длинную команду в чате, прокручивает журнал, дописывает данные и проверяет сворачивание истории при завершении ответа.

## Публичный API

### [LazyListScope.auroraToolResult](../commonMain/AuroraToolResult.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `event` | `ToolEvent` | Да | — | Действие с актуальным результатом |
| `expanded` | `Boolean` | Да | — | Добавить вывод в ленту |
| `onExpandedChange` | `(Boolean) -> Unit` | Да | — | Запрос нового состояния |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор заголовка |
| `services` | `ChatServices` | Нет | `ChatServices()` | Доступ к файлам и диаграммам |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Обработчик внешних действий |

### [ToolEvent](../../../../composer/agent-chat/commonMain/ChatModel.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Уникальный ключ события |
| `title` | `String` | Да | — | Название в строке |
| `status` | `WorkStatus` | Да | — | `Waiting`, `Running`, `Completed`, `Stopped` или `Failed` |
| `kind` | `ToolKind` | Нет | `ToolKind.Other` | Тип действия и иконка |
| `content` | `List<ToolContent>` | Нет | `emptyList()` | Блоки в исходном порядке |
| `subagentId` | `String?` | Нет | `null` | Идентификатор дочернего агента в чате |
| `detailLabel` | `String?` | Нет | `null` | Подпись первого текстового блока без явного пути. В буфер попадает только содержимое. |

Свойство `ToolKind.acp: String` возвращает код действия из таблицы. Например, `ToolKind.SwitchMode.acp` возвращает `"switch_mode"`.

### [ToolKind.fromAcp](../../../../composer/agent-chat/commonMain/ChatModel.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `kind` | `String?` | Да | — | Код ACP. Неизвестный код или `null` даёт `Other` |

| ACP | ToolKind | Иконка Aurora |
|---|---|---|
| `read` | `Read` | `FileText` |
| `edit` | `Edit` | `FilePenLine` |
| `delete` | `Delete` | `Trash2` |
| `move` | `Move` | `FolderInput` |
| `search` | `Search` | `SearchOutline` |
| `execute` | `Execute` | `Terminal` |
| `think` | `Think` | `Brain` |
| `fetch` | `Fetch` | `Globe` |
| `switch_mode` | `SwitchMode` | `ArrowLeftRight` |
| `other` | `Other` | `Wrench` |

### [ToolContent.Console](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `command` | `String` | Да | — | Команда |
| `output` | `String` | Нет | `""` | Полный переданный вывод |
| `workingDirectory` | `String?` | Нет | `null` | Рабочая папка |
| `exitCode` | `Int?` | Нет | `null` | Известный код возврата |

### [ToolContent.Console.copy](../../../../composer/agent-chat/commonMain/ToolContent.kt)

При изменении статуса процесса можно сохранить уже полученный вывод. Например, вызов `console.copy(exitCode = 0)` возвращает новую версию того же блока. Исходная версия остаётся доступной.

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `command` | `String` | Нет | `this.command` | Полный текст команды |
| `output` | `String?` | Нет | `null` | Заменить журнал. При `null` сохранить прежний, при `""` очистить |
| `workingDirectory` | `String?` | Нет | `this.workingDirectory` | Рабочая папка |
| `exitCode` | `Int?` | Нет | `this.exitCode` | Код завершения, если он известен |

### [ToolContent.Console.appendOutput(delta: String): Console](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `delta` | `String` | Да | — | Только новая часть вывода, с исходными пробелами и переводами строк |

Для следующей порции выполните `val next = console.appendOutput("BUILD SUCCESSFUL\n")` и передайте `event.copy(content = listOf(next))`, если консоль — единственный блок. Исходное значение остаётся прежним. Пустая порция возвращает тот же экземпляр. Если список уже вычислил границы строк, при добавлении пересчитывается только хвост индекса. Если источник передаёт весь журнал заново, замените значение через `console.copy(output = log)`, чтобы не продублировать строки.

### [ToolContent.Diff](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `text` | `String` | Да | — | Текст изменений |
| `path` | `String?` | Нет | `null` | Путь к файлу |

### [ToolContent.Markdown](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `text` | `String` | Да | — | Исходный Markdown |
| `path` | `String?` | Нет | `null` | Путь для выделения и копирования |

### [ToolContent.Image](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `file` | `ChatFile` | Да | — | Рисунок и данные просмотра |

### [ToolContent.Code](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `text` | `String` | Да | — | Исходный код |
| `language` | `String` | Нет | `""` | Язык подсветки |
| `path` | `String?` | Нет | `null` | Путь для выделения и копирования |

### [ToolContent.Text](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `text` | `String` | Да | — | Обычный текст |
| `path` | `String?` | Нет | `null` | Путь для выделения и копирования |

### [ToolContent.File](../../../../composer/agent-chat/commonMain/ToolContent.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `file` | `ChatFile` | Да | — | Файловое вложение |
