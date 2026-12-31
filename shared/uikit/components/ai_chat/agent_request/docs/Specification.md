# AuroraAgentRequest

Карточка показывает активный вопрос агента или отдельно запрашивает разрешение на действие. Используйте её, когда очередь, черновики и результаты доставки принадлежат вызывающей стороне. Виджет чата подключает тот же компонент через [RequestPanel](../../../../composer/agent-chat/commonMain/RequestPanel.kt).

## Выбор формата

В минимальном примере пользователь выбирает один формат. Обработчик хранит черновик и локально подтверждает отправку.

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun SummaryQuestion() {
    val request = AgentRequest(
        RequestKey("agent", "summary"),
        listOf(ChatQuestion("format", "Как оформить резюме?", listOf("Кратко", "Подробно"))),
    )
    val key = AnswerKey(request.key, "format")
    var draft by remember { mutableStateOf(AnswerDraft()) }
    AuroraAgentRequest(
        queue = RequestQueue(pending = listOf(request), answers = mapOf(key to draft)),
        onInteraction = { action ->
            when (action) {
                is AgentRequestInteraction.Choose -> draft = draft.copy(choices = setOf(action.option))
                is AgentRequestInteraction.Submit -> if (draft.choices.isNotEmpty()) {
                    draft = draft.copy(outcome = RequestOutcome.Accepted)
                }
                else -> Unit
            }
        },
    )
}
```

Выберите «Подробно» и нажмите отправку. Заливка и галочка отмечают выбор, после отправки карточка показывает статус принятия. Для нескольких вариантов добавьте `multiple = true` в `ChatQuestion`. В обработчике `Choose` переключайте принадлежность варианта множеству `draft.choices`. Роль варианта меняется с радиокнопки на флажок. Для одновременного ввода текста добавьте `freeText = true` и сохраняйте `Edit.text` в черновике. [QuestionForm](../commonMain/AgentRequest.kt)

## Состав

[Вариант ответа](../../items/request_option/docs/Specification.md) работает как радиокнопка при одиночном выборе и как флажок при множественном.

## Обязательный ответ и навигация

Для пакета вопросов используйте тот же редьюсер, что и чат. Он проверяет обязательные вопросы перед запросом к серверу.

```kotlin
@Composable
fun RequestQuestionnaire() {
    val request = AgentRequest(RequestKey("agent", "report"), listOf(
        ChatQuestion("folder", "Какую папку использовать?"),
        ChatQuestion("format", "Какой формат выбрать?", listOf("Кратко", "Подробно"), required = false),
    ))
    val state = remember { AgentChatState("report").also { it.enqueue(request) } }
    AuroraAgentRequest(
        queue = state.requests,
        onInteraction = { action ->
            when (action) {
                is AgentRequestInteraction.Navigate -> state.goTo(action.step)
                is AgentRequestInteraction.Edit -> state.answer(action.key, action.text)
                is AgentRequestInteraction.Choose -> state.choose(action.key, action.option)
                is AgentRequestInteraction.Skip -> state.skip(action.key)
                is AgentRequestInteraction.Submit -> state.submit(action.decision)?.let { println(it) }
                is AgentRequestInteraction.CheckOutcome -> println(ChatAction.CheckAnswer(state.chatId, action.key))
            }
        },
    )
}
```

Перейдите ко второму вопросу с пустой папкой и нажмите отправку. Очередь возвращает карточку к обязательному вопросу и показывает ошибку. Введите название, перейдите к формату, вернитесь назад и проверьте, что ввод сохранился. На втором шаге нажмите «Пропустить» и отправьте ответы. Действие содержит название папки и пометку о пропуске формата. Пока транспорт ожидает результат, ввод и отправка блокируются. Desktop-тест `requiredAnswerReturnsToMissingStepAndTextSurvivesNavigation` проверяет возврат к обязательному вопросу, сохранность текста и вариантов, затем блокировку при отправке. [Очередь и проверка](../../../../composer/agent-chat/commonMain/Requests.kt) · [Desktop-тест](../desktopTest/AgentRequestTest.kt)

## Разрешение и повтор

Поставьте разрешение в очередь перед следующим вопросом, чтобы решения отправлялись отдельно от ответов.

```kotlin
@Composable
fun PermissionRequest() {
    val request = AgentRequest(
        key = RequestKey("agent", "read-file"),
        permission = PermissionDetails(
            action = "Разрешить чтение файла?",
            target = "notes.md",
            scope = "Текущий сеанс",
            decisions = linkedMapOf("allow_once" to "Разрешить один раз", "deny" to "Отклонить"),
        ),
    )
    val later = AgentRequest(
        RequestKey("agent", "folder"),
        listOf(ChatQuestion("folder", "Какую папку использовать?")),
    )
    val state = remember {
        AgentChatState("permissions").also {
            it.enqueue(request)
            it.enqueue(later)
        }
    }
    AuroraAgentRequest(
        queue = state.requests,
        onInteraction = { action ->
            when (action) {
                is AgentRequestInteraction.Submit -> state.submit(action.decision)?.let { println(it) }
                is AgentRequestInteraction.CheckOutcome -> println(ChatAction.CheckAnswer(state.chatId, action.key))
                is AgentRequestInteraction.Edit -> state.answer(action.key, action.text)
                else -> Unit
            }
        },
    )
}
```

Нажмите «Отклонить». `Submit("deny")` передаёт ID решения для активного разрешения. Следующий вопрос остаётся в очереди. Сервер может подтвердить, отклонить, закрыть запрос или сообщить об истечении срока. Если принята только часть ответов, карточка показывает число принятых, а остальные остаются в пакете. [Формирование пакета и применение результата](../../../../composer/agent-chat/commonMain/Requests.kt)

Для временного сбоя свяжите результат попытки с `AnswerResult(RequestOutcome.Unknown)` через `state.receipt`. Карточка предложит проверить исход через `CheckOutcome(key)`, а решения будут отключены. При `AnswerResult(RequestOutcome.Rejected, retryAllowed = true)` кнопки решений снова доступны. При `retryAllowed = false` повтор остаётся отключён. Восстановление через `queue.restoring()` показывает проверку запроса и блокирует карточку до подтверждения. Desktop-тест `permissionUsesDecisionIdAndUnknownOutcomeCanOnlyBeChecked` проверяет ID, отсутствие следующего вопроса, блокировку и безопасный повтор. [Обработка статусов](../commonMain/AgentRequest.kt) · [Desktop-тест](../desktopTest/AgentRequestTest.kt)

В чате вызовите [`state.connection("offline")`](../../../../composer/agent-chat/commonMain/AgentChatState.kt) до получения квитанции. Ответ перейдёт из `Sending` в `Unknown`. После `state.connection(null)` можно проверить результат. Запоздалую квитанцию передайте в `state.receipt` с исходной попыткой. В [RequestDeliveryTest](../../../../composer/agent-chat/commonTest/RequestDeliveryTest.kt) сценарий `disconnectPreservesDraftAndUnknownDecisionUntilLateReceipt` проверяет, что повторная квитанция не добавляет вторую запись. Если сервер разрешил повтор, выберите решение заново. Метод [`RequestQueue.submit`](../../../../composer/agent-chat/commonMain/Requests.kt) передаёт только новый идентификатор решения без текста предыдущего выбора.

## Размеры, фокус и движение

Enter и пробел активируют кнопку или вариант. В поле ответа Enter добавляет строку, Escape снимает фокус и сохраняет черновик. На кнопке внутри [панели чата](../../../../composer/agent-chat/commonMain/RequestPanel.kt) Escape запрашивает остановку активного хода, если она доступна и нет режима редактирования. Самостоятельная карточка остановку не запрашивает.

В [Desktop-тестах](../desktopTest/AgentRequestTest.kt) `escapeStopsOnlyAnActiveTurnAndNeverGrantsPermission` проверяет единственное событие остановки, `changingPermissionDuringPressCancelsActivation` проверяет отмену касания при смене разрешения, а `longOptionsWrapAndRemainAvailableByTouchAndKeyboard` сравнивает высоту вариантов и проверяет оба способа выбора.

При ширине 320 dp длинные варианты и действия переносятся. При ограниченной высоте карточка прокручивается. Tab и Shift+Tab перемещают фокус, а в поле ввода появляется каретка. Выбранный вариант отмечается заливкой и галочкой. В примере с анкетой смените вопрос при стандартной теме и в `AuroraTheme(ThemeMode.AuroraDark)`. Изменение высоты следует `motion.gentleSpring`. При нулевой длительности `Aurora.motion.normal` размеры обновляются сразу. Статусы объявляются через семантику LiveRegion. [Карточка и поле](../commonMain/AgentRequest.kt) · [Motion](../../../../motion/motion/commonMain/chat/DecisionPanelMotion.kt)

## Условия приёмки

- **REQ-01.** Введите текст, перейдите назад, затем вернитесь к этому вопросу. Введённое должно сохраниться. При отправке незаполненного обязательного вопроса карточка возвращает пользователя к нему. На Desktop это проверяет [requiredAnswerReturnsToMissingStepAndTextSurvivesNavigation](../desktopTest/AgentRequestTest.kt).
- **REQ-02.** Выберите решение для запроса разрешения. Обработчик получает его идентификатор. Отправка обычного ответа не подтверждает разрешение.
- **REQ-03.** Если результат неизвестен, доступна проверка уже отправленного ответа. Повтор возможен только после явного разрешения на повтор. На Desktop [permissionUsesDecisionIdAndUnknownOutcomeCanOnlyBeChecked](../desktopTest/AgentRequestTest.kt) проверяет передачу идентификатора и отсутствие повторной отправки до сверки.

## API

### `AuroraAgentRequest(queue, onInteraction, modifier, enabled, subagentTitle)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `queue` | `RequestQueue` | Да | — | Текущий пакет, шаг, черновики и статусы. Пустая очередь скрывает карточку. |
| `onInteraction` | `(AgentRequestInteraction) -> Unit` | Да | — | Получает действие при активации. Вызывающая сторона обновляет очередь и публикует результат доставки. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор внешней карточки. |
| `enabled` | `Boolean` | Нет | `true` | Разрешает ввод, переходы, отправку и проверку исхода для `Unknown`, пока очередь разблокирована. |
| `subagentTitle` | `String?` | Нет | `null` | Имя источника при наличии `subagentId`. При отсутствии имени выводится ID. |

[Объявления компонента и событий](../commonMain/AgentRequest.kt)

### `AgentRequestInteraction.Navigate(step)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `step` | `Int` | Да | — | Индекс целевого шага с нуля. |

### `AgentRequestInteraction.Choose(key, option)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `key` | `AnswerKey` | Да | — | Ключ ответа. |
| `option` | `String` | Да | — | Вариант для выбора или переключения. |

### `AgentRequestInteraction.Edit(key, text)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `key` | `AnswerKey` | Да | — | Ключ ответа. |
| `text` | `String` | Да | — | Полный новый текст ответа. |

### `AgentRequestInteraction.Skip(key)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `key` | `AnswerKey` | Да | — | Ключ необязательного вопроса. |

### `AgentRequestInteraction.Submit(decision)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `decision` | `String?` | Нет | `null` | Ключ решения из `PermissionDetails.decisions`. Значение `null` отправляет пакет вопросов. |

### `AgentRequestInteraction.CheckOutcome(key)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `key` | `AnswerKey` | Да | — | Ключ ответа с неизвестным результатом. |

`RequestOutcome` принимает значения `Editing`, `Sending`, `Accepted`, `Rejected`, `Unknown`, `Closed` и `Expired`. [Общие модели очереди](../../../../composer/agent-chat/commonMain/Requests.kt)
