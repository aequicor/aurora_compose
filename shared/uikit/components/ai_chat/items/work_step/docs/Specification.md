# Этап работы

`AuroraWorkStep` группирует действия агента под одним названием. В карточке проверки можно оставить итог видимым, пока список вызовов закрыт. Для нескольких этапов с общей шкалой используйте [AuroraWorkHistory](../../../work_history/docs/Specification.md), для вывода одной операции без этапа — [auroraToolResult](../../../tool_result/docs/Specification.md).

Разместите пример в `AuroraTheme`. Импорты подходят для всех примеров статьи.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep

@Composable
fun WorkStepSummaryExample() {
    AuroraWorkStep(WorkStep("review", "Проверка сборки", WorkStatus.Completed, summary = "Ошибок нет"))
}
```

У этапа без вызовов видны маркер, заголовок и итог. Счётчика, стрелки и команды раскрытия нет. Если `summary` отсутствует, пуст или состоит из пробельных символов, останется только заголовок. В этом случае помощник чтения с экрана получает статус этапа без признака раскрытия. Семантику и высоту на Desktop проверяет [emptyStepAnnouncesOnlyItsStatusAndOmitsBlankSummary](../desktopTest/WorkStepTest.kt). Решение о доступности принимает [WorkStepContent](../commonMain/AuroraWorkStep.kt) по списку вызовов.

## Состав

- [Строка вызова](../../tool_call/docs/Specification.md) показывает название и статус одной операции внутри этапа.
- [Размышление](../../thinking/docs/Specification.md) сначала показывает поток рассуждения, а после завершения оставляет краткий фрагмент с доступом к полному тексту.
- [Результат инструмента](../../../tool_result/docs/Specification.md) позволяет раскрыть отдельный вызов, сохраняя состояние соседних операций.
- [Панель вывода](../../tool_output/docs/Specification.md) отображает данные раскрытого вызова в формате `ToolEvent.kind` и прикреплённые файлы.

## STEP-01. Вложенный результат

```kotlin
@Composable
fun WorkStepOutputExample() {
    val call = ToolEvent("read", "README.md", WorkStatus.Completed, ToolKind.Read,
        content = listOf(ToolContent.Text("Сборка готова")))
    AuroraWorkStep(WorkStep("inputs", "Чтение проекта", WorkStatus.Completed, listOf(call)))
}
```

1. Нажмите «Чтение проекта». Под заголовком появится «README.md». Откройте вызов. В панели виден текст «Сборка готова».
2. Закройте сам этап и снова откройте. Вложенная панель вернётся в открытом состоянии.
3. При обновлении данных передайте новый текст с прежними `step.id` и `event.id`. Открытая панель покажет новую версию. Смена идентификатора этапа сбрасывает локальный выбор, а новый идентификатор вызова начинает со скрытого вывода.

[Автономный компонент](../commonMain/AuroraWorkStep.kt) сохраняет заголовок даже для единственного вызова без итога. В [WorkHistory](../../../work_history/commonMain/WorkHistory.kt) завершённый этап из одного события на компьютере показывает сразу строку операции. Промежуточный итог остаётся под ней. Итог и финальный ответ используют один Markdown-рендерер [ReadDocument](../../../../../composer/agent-chat/commonMain/editor/DocumentField.kt). Ссылки, списки и блоки кода видны уже во время работы агента. В сенсорной раскладке заголовок сохраняется. В полной истории состояние вложенных результатов хранится по паре идентификаторов этапа и вызова. Для соседних вызовов выбирайте разные идентификаторы.

[ToolOutputBody](../../tool_output/commonMain/ToolOutput.kt) отвечает за текст, Markdown, код, изменения и вложения. Для просмотра файла передайте его в `ToolEvent.files`. Файловые операции и диаграммы подключаются через `services`, а запросы открыть ссылку поступают в `onAction`. [Автономная панель](../../../../../composer/agent-chat/commonMain/ChatUi.kt) не загружает переписку дочернего агента. Для переходов в неё используйте [виджет чата](../../../../../composer/agent-chat/docs/Specification.md).

## STEP-02. Завершение этапа

```kotlin
@Composable
fun WorkStepCompletionExample() {
    var running by remember { mutableStateOf(true) }
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val call = ToolEvent("build", "gradle check", status, ToolKind.Execute,
        content = listOf(ToolContent.Console("gradle check", "12 тестов пройдено")))
    val result = if (running) null else "Проверка завершена"
    Column {
        AuroraWorkStep(WorkStep("tests", "Запуск тестов", status, listOf(call), result))
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}
```

Пока `status == WorkStatus.Running`, список изначально открыт. Нажмите «Завершить». Вызовы свернутся, появится «Проверка завершена». Теперь откройте этап вручную. После «Повторить» и следующего завершения список останется открытым. Если пользователь закроет его вручную, новый запуск с тем же идентификатором сохранит выбор. За приоритет ручного управления отвечает [AuroraWorkStep](../commonMain/AuroraWorkStep.kt). Автоматическое открытие зависит от статуса всего этапа. Статус отдельного вызова на него не влияет.

У любого активного этапа фиолетовое кольцо, в том числе при одном вызове. В примере выше замените «Запуск тестов» на пустую строку. Появится случайная нейтральная подпись. При передаче названия движка оно сразу появится вместо неё. Единые правила описаны в [WORK-04](../../../work_history/docs/Specification.md#название-и-индикатор-активного-этапа).

## STEP-03. Завершение вложенного вызова

```kotlin
@Composable
fun WorkStepNestedStreamExample() {
    var streaming by remember { mutableStateOf(true) }
    val thought = ToolEvent("plan", "План проверки", if (streaming) WorkStatus.Running else WorkStatus.Completed, ToolKind.Think,
        content = listOf(ToolContent.Markdown(if (streaming) "Проверяю поиск" else "Проверяю поиск и **порядок заметок**.")))
    val check = ToolEvent("check", "Сортировка", WorkStatus.Completed, content = listOf(ToolContent.Text("Порядок сохранён")))
    Column {
        AuroraWorkStep(WorkStep("review", "Проверка", WorkStatus.Running, listOf(thought, check)))
        AuroraButton(if (streaming) "Готово" else "Повторить", { streaming = !streaming })
    }
}
```

Откройте «Сортировка» и нажмите «Готово». Меняется только первый вызов. Под заголовком «План проверки» теперь можно открыть [полный документ](../../thinking/docs/Specification.md). Строка «Порядок сохранён» остаётся видимой. Пока у самого этапа статус `Running`, он остаётся открытым без ручного выбора. Нажмите «Повторить», чтобы увидеть незавершённый текст в той же строке истории.

Для простого текста и Markdown [ToolEventRow](../../../tool_result/commonMain/ToolEventRow.kt) выбирает [ThinkingItem](../../thinking/commonMain/AuroraThinking.kt), если у рассуждения нет команды, файлов или дочернего агента. Пустая строка в начале потока допустима. После завершения пустого вызова останется заголовок без превью. Тест Desktop [nestedStreamEndsWithoutTogglingParentOrSibling](../desktopTest/WorkStepTest.kt) проверяет положение заголовка при поступлении первой порции, видимость обоих результатов и отсутствие запроса родителю.

## Состояние у родителя

В чате с переданным `ChatSlots.expandedWork`, включая пустое множество, текущий этап открыт до завершения. Заголовок в это время не предлагает сворачивание. Попробуйте открыть и закрыть содержимое одного вызова. Соседние вызовы и заголовок остаются на месте. После завершения этапа заголовок управляет всей группой. Это поведение одинаково в студии и в [журнале мастера](../../../../../composer/agent-chat/docs/Specification.md). Отдельный `AuroraWorkStep` с `onExpandedChange` позволяет родителю управлять раскрытием напрямую.

```kotlin
@Composable
fun ControlledWorkStepExample() {
    var open by remember { mutableStateOf(false) }
    val call = ToolEvent("verify", "Сравнение", WorkStatus.Completed, content = listOf(ToolContent.Text("Отличий нет")))
    val step = WorkStep("audit", "Сравнение результатов\nна двух платформах",
        WorkStatus.Completed, listOf(call), summary = "Готово")
    Column {
        AuroraWorkStep(step, expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}
```

Нажмите заголовок, затем сразу кнопку под итогом. Оба действия управляют одним значением, а переход меняет направление с текущего кадра. Заголовок сообщает родителю запрошенное значение через `onExpandedChange`. При явном `expanded` состояние меняется после обновления параметра. Если передать только `expanded`, нажатие не изменит его. При `expanded = null` карточка записывает локальный выбор перед вызовом обработчика. Изменения параметров, автоматическое завершение и нажатия на вложенные вызовы не вызывают этот обработчик.

## Ввод, доступность и размеры

[selectableDisclosure](../../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) даёт заголовку с вызовами роль кнопки. Tab и Shift+Tab обходят доступные заголовки и действия открытых результатов. Enter, Enter цифрового блока и пробел на компьютере переключают текущий уровень при отпускании. Для этапа с вызовами состояние сообщает статус и раскрытие. Клавиатурный фокус и наведение проявляют стрелку без усиления контура.

Нажмите и отпустите основную кнопку мыши в одной точке. Список переключится. Если протянуть мышь по тексту дальше 2 dp, действие отменяется, текст заголовка не выделяется. В сенсорной раскладке применяется кнопка Aurora, стрелка видна сразу. Внешнее закрытие не запрашивает новый фокус. Внутри чата [DisclosureTarget.hold](../../../../../motion/motion/commonMain/chat/DisclosureAnchor.kt) помогает удержать положение заголовка в ленте.

Ширина определяется родителем. В стандартной теме внутренние отступы составляют 12 dp по горизонтали и 8 dp по вертикали. [WorkStepContent](../commonMain/AuroraWorkStep.kt) оставляет под заголовок от 24 dp на компьютере и от 48 dp на сенсорном экране. Название переносится без ограничения двумя строками. [StepAlignment](../commonMain/AuroraWorkStep.kt) использует высоту первой строки для счётчика, стрелки и [маркера](../../../work_history/commonMain/WorkHistory.kt). На ширине 320 dp сравните их положение с первой строкой последнего примера.

## Motion

- [workArrow и stageHoverAlpha](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt) поворачивают и проявляют стрелку за 120 мс. [WorkDetails](../../../../../motion/motion/commonMain/chat/WorkSectionMotion.kt) изменяет видимую высоту списка за 220 мс. Повторное нажатие перенаправляет движение.
- При автоматическом завершении [workSection и StageResult](../../../../../motion/motion/commonMain/chat/WorkSectionMotion.kt) за 360 мс сворачивают вызовы и одновременно раскрывают новый итог. Если итог уже был видимым, он остаётся на месте относительно содержимого.
- Добавьте вызов с новым идентификатором во время выполнения открытого этапа. На компьютере [rememberWorkArrival](../../../../../motion/motion/commonMain/chat/WorkArrivalMotion.kt) продлевает линию и проявляет содержимое. Смена названия с прежним идентификатором не повторяет вход.
- Повторите пример под темой с `motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO)`. Импортируйте `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Раскрытие и поворот станут мгновенными.

## Проверки

[WorkStepTest](../desktopTest/WorkStepTest.kt) проверяет самостоятельный этап на Desktop. В `singleEventKeepsTheHeadingAndItsOutputThroughUpdates` проверяются клавиатура, синтетическое касание, сохранение вывода и сброс по идентификатору. `controlledReversalAndAutomaticCompletionHaveSeparateOwners` измеряет высоту в промежуточных кадрах и отличает запрос пользователя от изменения модели. `wrappedHeadingAlignsMarkerAndCountWithTheFirstLine` сравнивает координаты и пиксели маркера в обеих темах при изменённых интервалах. [Примеры статьи](../desktopTest/WorkStepArticleExamples.kt) входят в компиляцию Desktop.

## Параметры

### [AuroraWorkStep](../commonMain/AuroraWorkStep.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `step` | `WorkStep` | Да | — | Описание этапа и вложенных операций |
| `modifier` | `Modifier` | Нет | `Modifier` | Внешний контейнер этапа |
| `expanded` | `Boolean?` | Нет | `null` | Внешнее раскрытие списка вызовов, при null действует локальный режим |
| `onExpandedChange` | `((Boolean) -> Unit)?` | Нет | `null` | Запрос нового состояния по нажатию на заголовок |
| `services` | `ChatServices` | Нет | `ChatServices()` | Сервисы вложенных результатов |
| `onAction` | `(ChatAction) -> Unit` | Нет | `{}` | Внешние действия, например переход по ссылке |

### [WorkStep](../../../../../composer/agent-chat/commonMain/ChatModel.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `id` | `String` | Да | — | Стабильный идентификатор этапа |
| `title` | `String` | Да | — | Заголовок |
| `status` | `WorkStatus` | Да | — | `Waiting`, `Running`, `Completed`, `Failed` или `Stopped` |
| `events` | `List<ToolEvent>` | Нет | `emptyList()` | Список [вызовов](../../../tool_result/docs/Specification.md) |
| `summary` | `String?` | Нет | `null` | Необязательный итог в Markdown под списком |
