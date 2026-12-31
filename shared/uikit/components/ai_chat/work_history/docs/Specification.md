# Ход работы агента

`AuroraWorkHistory` показывает этапы подготовки одного ответа. Пользователь видит итог каждого этапа и может проверить отдельные вызовы. Если нужен только вывод одной операции, используйте [auroraToolResult](../../tool_result/docs/Specification.md).

Вставьте примеры в `AuroraTheme`. Импорты первого примера подходят для всей статьи.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun CompletedHistoryExample() {
    AuroraWorkHistory(listOf(
        WorkStep("lint", "Проверка стиля", WorkStatus.Completed, summary = "Ошибок нет"),
    ))
}
```

Откройте заголовок. Появятся название этапа и итог. У него нет вызовов, поэтому вторая кнопка раскрытия не нужна. Передайте `emptyList()` и раскройте историю. Вместо этапов появится пояснение об отсутствии истории. При пустом, пробельном или отсутствующем `title` функция [workTitle](../commonMain/WorkHistory.kt) формирует заголовок с локализованным счётчиком. Собственное название заменяет подпись целиком.

## Состав

- [Этап работы](../../items/work_step/docs/Specification.md) объединяет вызовы с общей целью и сохраняет итог на виду при сворачивании.
- [Строка вызова](../../items/tool_call/docs/Specification.md) обозначает отдельную операцию на шкале и показывает её статус.
- [Размышление](../../items/thinking/docs/Specification.md) позволяет прочитать рассуждение агента по мере поступления текста.
- [Результат инструмента](../../tool_result/docs/Specification.md) связывает строку операции с её подробностями. Каждый вызов можно раскрыть отдельно.
- [Панель вывода](../../items/tool_output/docs/Specification.md) показывает команду, текст результата и файлы внутри раскрытого вызова.
- [Потоковый текст](../../streaming_text/docs/Specification.md) выводит новые фрагменты рассуждения или Markdown по мере обновления `ToolEvent.content`.

## WORK-01. Управление историей

```kotlin
@Composable
fun ControlledHistoryExample() {
    var open by remember { mutableStateOf(false) }
    val steps = listOf(
        WorkStep("read", "Чтение проекта", WorkStatus.Completed),
        WorkStep("check", "Проверка сборки", WorkStatus.Running),
    )
    Column {
        AuroraWorkHistory(steps, title = "План", expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}
```

Нажмите «План», затем сразу нажмите заголовок снова. Изменение высоты разворачивается с текущего кадра, а заголовок остаётся на месте. Кнопка под историей меняет то же значение извне. [AuroraWorkHistory](../commonMain/AuroraWorkHistory.kt) сообщает в `onExpandedChange` желаемое значение при активации заголовка. Пока родитель не передаст новое `expanded`, раскрытие не изменится. Если передать `expanded` без обработчика, нажатие не меняет заданное значение.

Для автоматического раскрытия опустите `expanded`.

```kotlin
@Composable
fun LiveHistoryExample() {
    var running by remember { mutableStateOf(true) }
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val calls = listOf(ToolEvent("build", "Сборка", status, content = listOf(ToolContent.Text("Модули проверены"))))
    Column {
        AuroraWorkHistory(listOf(
            WorkStep("verify", "Проверки", status, calls, if (running) "Идёт сборка" else "Готово"),
        ))
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}
```

Сначала история открыта. Нажмите «Завершить». При завершении последнего активного этапа она автоматически свернётся. Нажмите «Повторить» и вручную закройте заголовок. Последующие обновления текста сохранят выбор, пока не изменится сам факт наличия активных этапов. [AuroraWorkHistory](../commonMain/AuroraWorkHistory.kt) определяет активность по `WorkStep.status == WorkStatus.Running`. Статуса отдельного вызова для этого недостаточно. Автоматические и внешние изменения не отправляют запрос в `onExpandedChange`.

## WORK-02. Итог и вложенное раскрытие

```kotlin
@Composable
fun NestedHistoryExample() {
    val check = ToolEvent("verify", "Запуск тестов", WorkStatus.Completed, ToolKind.Execute,
        content = listOf(ToolContent.Console("gradle check", "12 тестов пройдено")))
    AuroraWorkHistory(
        listOf(WorkStep("tests", "Тесты", WorkStatus.Completed,
            listOf(check, ToolEvent("lint", "Проверка стиля", WorkStatus.Completed)), "Успешно")),
        expanded = true,
    )
}
```

1. Нажмите «Тесты», затем «Запуск тестов». Виден полный вывод.
2. Закройте «Тесты». Итог «Успешно» остаётся под заголовком этапа.
3. Откройте этап. Вывод снова раскрыт. Если обновить `content` при прежних идентификаторах, появится новый текст. Другой `event.id` получит собственное состояние.

[WorkHistory](../commonMain/WorkHistory.kt) хранит раскрытие этапов по `step.id`, вызовов по паре `step.id` и `event.id`. Используйте разные идентификаторы для соседних этапов и разные идентификаторы вызовов внутри одного этапа. Значение внешнего `expanded` управляет только всей историей. Пока пользователь не вмешался, выполняющийся этап открыт, остальные закрыты. Ручная настройка этапа имеет приоритет. При смене всей переписки примените `key(responseId)` вокруг компонента, чтобы идентификаторы нового ответа не унаследовали прежний выбор.

Оставьте в последнем примере только `listOf(check)`. На компьютере [WorkStep.standalone](../../../../composer/agent-chat/commonMain/ChatUi.kt) показывает завершённый одиночный вызов сразу, а «Успешно» остаётся под ним. Откройте «Запуск тестов», чтобы прочитать результат. Во время работы, на сенсорном экране и для нескольких событий сохраняется заголовок этапа. Счётчик смешанного списка учитывает и Thinking, и инструменты.

## WORK-03. Полный ход работы

В 35 вызовах один и тот же ID связывает запуск, частичный вывод и результат. Сначала агент изучает файлы, затем поручает тесты и мобильную проверку двум субагентам, меняет поиск, воспроизводит и исправляет два сбоя, проверяет браузер и сборку. Продолжительность зависит от вида операции и объёма данных. Консоль получает код выхода только после завершения. Этап в работе открыт, вывод каждого инструмента по умолчанию свёрнут. Нажмите на вызов, чтобы наблюдать за поступающим выводом. Следующие обновления сохраняют ручной выбор. При уменьшенном движении результат появляется целиком, длительность этапа сохраняется. На паузе время не идёт, а одиночный шаг показывает выбранный вызов целиком.

Откройте «AI mock» в селекторе состояния. Стрелка проходит по одному вызову, кнопка воспроизведения управляет паузой, 1× меняет скорость, переход к итогу завершает демонстрацию. Раскройте шаги и изучите содержимое. Линия тянется до нижнего края последнего раскрытого вывода. На узком экране заголовок вызова занимает одну строку. Задайте длинное название действия и наведите указатель. Конец текста плавно исчезнет перед статусом и стрелкой. При раскрытии проверьте полное название.

[NotesRun](NotesRun.kt) воспроизводит [AI mock](https://chatgpt.com/space/page_5a07e047a7908191ae4a4ccdb95122c6) без выполнения строк из примера. Выбор в [NotesPlayback](NotesPlayback.kt) меняет только локальную историю. Три записи Thinking поясняют план реализации, состояние пустой выдачи и результат проверки. Для просмотра дочерних чатов и сохранения черновика откройте [пример полного виджета](../../../../composer/agent-chat/docs/Specification.md).

На Desktop [theStandaloneHistoryDisplaysThinkingAndReplaysTheSameScript](../../../../composer/agent-chat/desktopTest/NotesRunUiTest.kt) проверяет раскрытие превью и переход к последнему этапу. Для сверки положения оси используются [TimelineCaptureTest](../desktopTest/TimelineCaptureTest.kt) и [измеритель](../../../../composer/agent-chat/visualTest/timeline.py).

## WORK-04. События одного ответа

Правила группировки опираются на `toChatTurn` из `ChatEngineConversationDataSourceImpl.kt` и `AuroraWorkTimeline.kt` модуля AI Studio в Heartbeat-v2. Если в конце пришло несколько текстов подряд, финальным становится только последний.

| Что пришло | Что видно в истории |
|---|---|
| Текст до первого события | Вступление перед этапами. Оно не увеличивает счётчик. |
| Thinking или вызов инструмента | Первая строка начинает этап. Следующие строки добавляются к нему до ближайшего текста. |
| Промежуточный итог | Группа сворачивается, итог остаётся под ней. Следующий промежуточный текст добавляет абзац без пустого этапа. |
| Один элемент | На компьютере завершённый этап представлен самой строкой. Нажатие раскрывает её подробности. На сенсорном экране сохраняется заголовок этапа. |
| Завершение ответа | Финальный текст виден под свёрнутой историей. Если этапов нет, заголовок истории не нужен. |
| Повтор события с тем же ID | Обновляется исходная строка. Порядок и выбор пользователя сохраняются. |

Передайте в [workMessage](../commonMain/WorkEntry.kt) накопленную последовательность для одного ответа. Ключ этапа задаёт первый элемент, название берётся у первого инструмента. Если инструментов нет, используется название первого Thinking.

```kotlin
@Composable
fun OrderedHistoryExample() {
    val done = WorkStatus.Completed
    val entries = listOf(
        WorkEntry.Item(ToolEvent("plan", "Thinking", done, ToolKind.Think,
            content = listOf(ToolContent.Text("Нужно проверить сборку")))),
        WorkEntry.Item(ToolEvent("read", "Открыть журнал", done, content = listOf(ToolContent.Text("12 тестов"))), "Проверка сборки"),
        WorkEntry.Text("report", "Все тесты прошли."),
        WorkEntry.Item(ToolEvent("save", "Сохранить отчёт", done, content = listOf(ToolContent.Text("report.txt")))),
        WorkEntry.Text("answer", "Отчёт готов."),
    )
    AuroraWorkHistoryWithAnswer(message = workMessage("reply", entries), expanded = true)
}
```

Откройте «Проверка сборки». Видны Thinking и «Открыть журнал». Строка «Сохранить отчёт» образует второй этап. Удалите последний текст, и ответ под историей исчезнет. Удалите также сохранение, и «Все тесты прошли.» станет финальным ответом. Два последовательных текста с разными ID сохраняются раздельно. Пробельные сообщения пропускаются.

Пока статус `Running`, текст на конце списка остаётся промежуточным. При `Completed` только последний текст переносится под историю. Для `Failed` и `Stopped` сохраняются полученные итоги. В [Агентский чат](../../../../composer/agent-chat/docs/Specification.md) передавайте тот же `AgentMessage` через `AgentChatState.receive` с новым номером ревизии.

## Ввод и доступность

В [WorkHeader](../commonMain/WorkHistory.kt) и заголовках этапов применяется [selectableDisclosure](../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt). Щелчок основной кнопкой мыши переключает соответствующий уровень при отпускании. Попробуйте два быстрых щелчка подряд. Случайное выделение слова сбрасывается. Протяните мышь по тексту дальше 2 dp — это выделение, история останется в прежнем состоянии. Уход за границы и перехват жеста отменяют нажатие. На сенсорном экране применяется обычная кнопка Aurora.

Tab и Shift+Tab обходят видимые действия. На Desktop между кнопкой этапа и первой строкой фокус проходит через выделяемый текст заголовка. Enter, Enter цифрового блока и пробел переключают текущий уровень. Заголовок сообщает состояние раскрытия, этап дополнительно сообщает статус. Вложенная стрелка проявляется при наведении или фокусе с клавиатуры, в сенсорной раскладке она видна сразу. Нажатие не усиливает границу. У самостоятельной истории нет специального обработчика Escape или принудительного переноса фокуса при программном сворачивании.

## Размеры и Motion

В «Анимации» выберите «Завершение потока». В открытом этапе «Поиск и панель заметок» строка [Thinking](../../items/thinking/docs/Specification.md) находится между чтением `NotesList.tsx` и изменением `searchNotes.ts`. Нажмите «Пуск» или выберите ключевой кадр. Последние строки затухают, первые две непустые строки проявляются по словам. Этап остаётся открытым. Можно остановиться на середине и перемотать назад. При возврате к «Раскрытию и сворачиванию» снова виден обычный пример истории.

[Запись внутри этапа](../desktopTest/AiChatHistoryRecordingTest.kt) использует тот же переход, что и самостоятельное превью. [ThinkingStoryboardTest](../../items/thinking/desktopTest/ThinkingStoryboardTest.kt) проверяет перемотку, паузу и положение соседних вызовов в обеих темах.

[Заголовок и шкала](../commonMain/WorkHistory.kt) занимают ширину родителя. Минимальная высота заголовка составляет 32 dp на компьютере и 44 dp на сенсорном экране, этапа — 24 и 48 dp соответственно. Внутри истории по умолчанию по 12 dp сбоку и 8 dp сверху и снизу. Между этапами 12 dp. Название этапа может переноситься, заголовок вызова остаётся однострочным. Для длинного журнала предоставьте прокрутку в родительском контейнере.

- [chatDisclosure и ChatHistoryReveal](../../../../motion/motion/commonMain/chat/ChatMotion.kt) меняют видимую высоту истории за 220 мс в стандартной теме. [workArrow](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) поворачивает обычную стрелку за 120 мс. Для раскрытого размышления действуют [правила результата](../../tool_result/docs/Specification.md).
- [WorkDetails и StageResult](../../../../motion/motion/commonMain/chat/WorkSectionMotion.kt) при ручном закрытии этапа убирают список вызовов, сохраняя итог. При автоматическом завершении переход занимает 360 мс. Если итог появляется впервые, он получает высоту по мере сворачивания вызовов.
- Добавьте вызов с новым идентификатором в открытый этап работающей истории. На компьютере [rememberWorkArrival](../../../../motion/motion/commonMain/chat/WorkArrivalMotion.kt) сначала продлевает линию, затем проявляет содержимое. При изменении подписи с прежним идентификатором этот переход не запускается заново.
- Повторите пример под родительской темой с `motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)`. Импорты — `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Раскрытие и поворот происходят без промежуточных кадров.

## Проверки

[WorkHistoryTest](../desktopTest/WorkHistoryTest.kt) проверяет самостоятельный компонент на Desktop. Метод `parentOwnsDisclosureAndReversalKeepsTheHeaderStill` измеряет движение края и следующего элемента в трёх положениях при смене направления. `summaryAndNestedOutputSurviveFolding` проверяет назначение единственного вызова, сохранение итога и обновление результата. `runningChangesResetTheAutomaticChoiceWithoutSendingAUserRequest` отличает автоматическое изменение от нажатия. В полном чате [draggingAHeadingSelectsButClickingItToggles](../../../../composer/agent-chat/desktopTest/MessageActionsTest.kt) проверяет выделение. [Примеры статьи](../desktopTest/WorkHistoryArticleExamples.kt) входят в компиляцию Desktop.

[WorkEntryTest](../commonTest/WorkEntryTest.kt) проверяет границы, последовательные тексты и поздние обновления. В [WorkHistoryTest](../desktopTest/WorkHistoryTest.kt) сценарий `orderedItemsShareOneStageAndTheAnswerStaysOutsideIt` проверяет размещение строк и финального ответа при ширине 320 dp.

## Параметры

### [AuroraWorkHistory](../commonMain/AuroraWorkHistory.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `steps` | `List<WorkStep>` | Да | — | Этапы в порядке показа |
| `modifier` | `Modifier` | Нет | `Modifier` | Контейнер истории |
| `title` | `String?` | Нет | `null` | Замена заголовка со счётчиком |
| `expanded` | `Boolean?` | Нет | `null` | Внешнее раскрытие, при null действует локальная логика |
| `onExpandedChange` | `((Boolean) -> Unit)?` | Нет | `null` | Запрос изменения при активации заголовка |
| `services` | `ChatServices` | Нет | `ChatServices()` | Подключает работу с файлами и диаграммами |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Действия вложенного содержимого, например открытие ссылки |

### [AuroraWorkHistoryWithAnswer](../commonMain/AuroraWorkHistory.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `message` | `AgentMessage` | Да | — | Этапы, вступление и ответ. Статус сообщения управляет автоматическим раскрытием, смена ID сбрасывает выбор |
| `modifier` | `Modifier` | Нет | `Modifier` | Контейнер истории |
| `title` | `String?` | Нет | `null` | Замена заголовка со счётчиком |
| `expanded` | `Boolean?` | Нет | `null` | Внешнее раскрытие, при null действует локальная логика |
| `onExpandedChange` | `((Boolean) -> Unit)?` | Нет | `null` | Запрос изменения при активации заголовка |
| `services` | `ChatServices` | Нет | `ChatServices()` | Подключает работу с файлами и диаграммами |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Действия вложенного содержимого, например открытие ссылки |

### [workMessage](../commonMain/WorkEntry.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Ключ ответа |
| `entries` | `List<WorkEntry>` | Да | — | Все события ответа в исходном порядке. ID уникальны для текстов и элементов вместе |
| `status` | `ReplyStatus` | Нет | `ReplyStatus.Completed` | Состояние ответа, одно из `Running`, `Completed`, `Stopped`, `Failed` |
| `time` | `String` | Нет | `""` | Время ответа в чате |

### [WorkEntry.Item](../commonMain/WorkEntry.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `event` | `ToolEvent` | Да | — | Вызов инструмента или Thinking с `ToolKind.Think`. ID берётся из события |
| `stageTitle` | `String` | Нет | `event.title` | Подпись группы, если этот элемент задаёт название |

### [WorkEntry.Text](../commonMain/WorkEntry.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Ключ текста |
| `text` | `String` | Да | — | Полный текст текущей ревизии |

### [WorkStep](../../../../composer/agent-chat/commonMain/ChatModel.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Стабильный идентификатор этапа |
| `title` | `String` | Да | — | Название этапа |
| `status` | `WorkStatus` | Да | — | `Waiting`, `Running`, `Completed`, `Failed` или `Stopped` |
| `events` | `List<ToolEvent>` | Нет | `emptyList()` | Вложенные [вызовы](../../tool_result/docs/Specification.md) |
| `summary` | `String?` | Нет | `null` | Итог, видимый и при закрытом этапе |
