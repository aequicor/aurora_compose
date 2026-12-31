# Ход работы агента

`AuroraWorkHistory` показывает этапы подготовки одного ответа. Пользователь видит итог каждого этапа и может проверить отдельные вызовы. Если нужен только вывод одной операции, используйте [AuroraToolResult](../../tool_result/docs/Specification.md).

Вставьте примеры в `AuroraTheme`. Импорты первого примера подходят для всей статьи.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.AuroraWorkHistory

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
- [Потоковый текст](../../streaming_text/docs/Specification.md) выводит новые фрагменты рассуждения или Markdown по мере обновления `ToolEvent.details`.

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
    val calls = listOf(ToolEvent("build", "Сборка", status, "Модули проверены"))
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
    val check = ToolEvent(
        "verify", "Запуск тестов", WorkStatus.Completed,
        details = "12 тестов пройдено", command = "gradle check", tool = ToolKind.Command,
    )
    AuroraWorkHistory(
        listOf(WorkStep("tests", "Тесты", WorkStatus.Completed, listOf(check), "Успешно")),
        expanded = true,
    )
}
```

1. Нажмите «Тесты», затем «Запуск тестов». Виден полный вывод.
2. Закройте «Тесты». Итог «Успешно» остаётся под заголовком этапа.
3. Откройте этап. Вывод снова раскрыт. Если обновить `details` при прежних идентификаторах, появится новый текст. Другой `event.id` получит собственное состояние.

[WorkHistory](../commonMain/WorkHistory.kt) хранит раскрытие этапов по `step.id`, вызовов по паре `step.id` и `event.id`. Используйте разные идентификаторы для соседних этапов и разные идентификаторы вызовов внутри одного этапа. Значение внешнего `expanded` управляет только всей историей. Пока пользователь не вмешался, выполняющийся этап открыт, остальные закрыты. Ручная настройка этапа имеет приоритет. При смене всей переписки примените `key(responseId)` вокруг компонента, чтобы идентификаторы нового ответа не унаследовали прежний выбор.

Уберите итог в последнем примере. На компьютере [WorkStep.standalone](../../../../composer/agent-chat/commonMain/ChatUi.kt) выводит единственный вызов напрямую, если итог отсутствует или пуст и у вызова нет `subagentId`. На сенсорном экране, при нескольких вызовах или при указанном дочернем агенте остаётся заголовок этапа. У этапа с вызовами справа виден их счётчик.

## WORK-03. Полный ход работы

Откройте «AI mock» в селекторе состояния. Стрелка проходит по одному вызову, кнопка воспроизведения управляет паузой, 1× меняет скорость, переход к итогу завершает демонстрацию. Раскройте шаги и изучите содержимое. Линия тянется до нижнего края последнего раскрытого вывода. На узком экране значок, подпись операции, статус и стрелка остаются рядом с первой строкой. В примере выше можно изменить текст задачи на «Проверить макет на 320 dp», чтобы увидеть перенос.

[NotesRun](NotesRun.kt) воспроизводит [AI mock](https://chatgpt.com/space/page_5a07e047a7908191ae4a4ccdb95122c6) без выполнения строк из примера. Выбор в [NotesPlayback](NotesPlayback.kt) меняет только локальную историю. Три записи Thinking поясняют план реализации, состояние пустой выдачи и результат проверки. Для просмотра дочерних чатов и сохранения черновика откройте [пример полного виджета](../../../../composer/agent-chat/docs/Specification.md).

На Desktop [theStandaloneHistoryDisplaysThinkingAndReplaysTheSameScript](../../../../composer/agent-chat/desktopTest/NotesRunUiTest.kt) проверяет раскрытие превью и переход к последнему этапу. Для сверки положения оси и переноса подписи используются [TimelineCaptureTest](../desktopTest/TimelineCaptureTest.kt) и [измеритель](../../../../composer/agent-chat/visualTest/timeline.py).

## Ввод и доступность

В [WorkHeader](../commonMain/WorkHistory.kt) и заголовках этапов применяется [selectableDisclosure](../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt). Щелчок основной кнопкой мыши переключает соответствующий уровень при отпускании. Попробуйте два быстрых щелчка подряд. Случайное выделение слова сбрасывается. Протяните мышь по тексту дальше 2 dp — это выделение, история останется в прежнем состоянии. Уход за границы и перехват жеста отменяют нажатие. На сенсорном экране применяется обычная кнопка Aurora.

Tab и Shift+Tab обходят видимые действия. Enter, Enter цифрового блока и пробел переключают текущий уровень. Заголовок сообщает состояние раскрытия, этап дополнительно сообщает статус. Вложенная стрелка проявляется при наведении или фокусе с клавиатуры, в сенсорной раскладке она видна сразу. Нажатие не усиливает границу. У самостоятельной истории нет специального обработчика Escape или принудительного переноса фокуса при программном сворачивании.

## Размеры и Motion

[Заголовок и шкала](../commonMain/WorkHistory.kt) занимают ширину родителя. Минимальная высота заголовка составляет 32 dp на компьютере и 44 dp на сенсорном экране, этапа — 24 и 48 dp соответственно. Внутри истории по умолчанию по 12 dp сбоку и 8 dp сверху и снизу. Между этапами 12 dp. Длинные подписи переносятся. Для длинного журнала предоставьте прокрутку в родительском контейнере.

- [chatDisclosure и ChatHistoryReveal](../../../../motion/motion/commonMain/chat/ChatMotion.kt) меняют видимую высоту истории за 220 мс в стандартной теме. [workArrow](../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) поворачивает обычную стрелку за 120 мс. Для раскрытого размышления действуют [правила результата](../../tool_result/docs/Specification.md).
- [WorkDetails и StageResult](../../../../motion/motion/commonMain/chat/WorkSectionMotion.kt) при ручном закрытии этапа убирают список вызовов, сохраняя итог. При автоматическом завершении переход занимает 360 мс. Если итог появляется впервые, он получает высоту по мере сворачивания вызовов.
- Добавьте вызов с новым идентификатором в открытый этап работающей истории. На компьютере [rememberWorkArrival](../../../../motion/motion/commonMain/chat/WorkArrivalMotion.kt) сначала продлевает линию, затем проявляет содержимое. При изменении подписи с прежним идентификатором этот переход не запускается заново.
- Повторите пример под родительской темой с `motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)`. Импорты — `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Раскрытие и поворот происходят без промежуточных кадров.

## Проверки

[WorkHistoryTest](../desktopTest/WorkHistoryTest.kt) проверяет самостоятельный компонент на Desktop. Метод `parentOwnsDisclosureAndReversalKeepsTheHeaderStill` измеряет движение края и следующего элемента в трёх положениях при смене направления. `summaryAndNestedOutputSurviveFolding` проверяет назначение единственного вызова, сохранение итога и обновление результата. `runningChangesResetTheAutomaticChoiceWithoutSendingAUserRequest` отличает автоматическое изменение от нажатия. В полном чате [draggingAHeadingSelectsButClickingItToggles](../../../../composer/agent-chat/desktopTest/MessageActionsTest.kt) проверяет выделение. [Примеры статьи](../desktopTest/WorkHistoryArticleExamples.kt) входят в компиляцию Desktop.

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

### [WorkStep](../../../../composer/agent-chat/commonMain/ChatModel.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Стабильный идентификатор этапа |
| `title` | `String` | Да | — | Название этапа |
| `status` | `WorkStatus` | Да | — | `Waiting`, `Running`, `Completed`, `Failed` или `Stopped` |
| `events` | `List<ToolEvent>` | Нет | `emptyList()` | Вложенные [вызовы](../../tool_result/docs/Specification.md) |
| `summary` | `String?` | Нет | `null` | Итог, видимый и при закрытом этапе |
