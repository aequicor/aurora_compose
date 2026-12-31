# Подсказки чата

`AuroraChatSuggestions` выводит варианты для упоминания, ссылки, файла или команды. Панель удобна рядом с собственным полем поиска. Приложение передаёт список и выбирает, что делать с нажатием. Для готовой вставки у каретки используйте [редактор запроса](../../prompt_composer/docs/Specification.md).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun CommandPanelExample() {
    val items = listOf(
        CompletionItem("run", "/run", "Команды", CompletionAction.Custom("run")),
        CompletionItem("diff", "/diff", "Команды", CompletionAction.Custom("diff")),
    )
    var index by remember { mutableIntStateOf(0) }
    AuroraChatSuggestions(items, { index = items.indexOf(it) }, selectedIndex = index)
}
```

Выберите `/diff`. В примере вторая строка получает заливку, поскольку обработчик меняет индекс. Замените обработчик на `{}`. Теперь при нажатии выбранной останется первая строка. [SuggestionPanel](../commonMain/AuroraChatSuggestions.kt) не выполняет команду и не закрывает окружающее окно.

## Состав

[Строка подсказки](../../items/suggestion_item/docs/Specification.md) показывает название и пояснение варианта. При выборе она передаёт исходный `CompletionItem` в `onChoose`.

## SUG-01. Порядок и идентичность

```kotlin
@Composable
fun GroupedPanelExample() {
    val ada = CompletionItem("ada", "Ада", "Люди", CompletionAction.Insert("Ада"))
    val profile = CompletionItem("ada", "Ада.md", "Файлы",
        CompletionAction.Attach(ChatFile("ada", "Ада.md", "text/markdown")))
    val alex = CompletionItem("alex", "Алекс", "Люди", CompletionAction.Insert("Алекс"))
    val input = listOf(ada, profile, ada.copy(title = "Повтор"), alex)
    val order = listOf(ada, alex, profile)
    var index by remember { mutableIntStateOf(1) }
    AuroraChatSuggestions(input, { index = order.indexOf(it) }, selectedIndex = index)
}
```

В [SuggestionRows](../commonMain/AuroraChatSuggestions.kt) остаётся первая запись каждой пары `category` и `id`. Категории следуют в порядке первого появления, внутри категории сохраняется порядок поступления. Поэтому в примере второй строкой будет Алекс. Повтор Ады скроется, файл с тем же идентификатором останется в другой категории. Индекс отсчитывается с нуля по отображаемым пунктам, заголовки не входят в счёт. Индекс за пределами списка снимает выделение. Передавайте обновлённые данные новым списком.

[CompletionAction](../../../../composer/agent-chat/commonMain/Completions.kt) определяет значок. У `Insert` это текст, у `Link` ссылка, у `Attach` скрепка, у `Custom` искры. Название и пояснение предоставляет владелец. [categoriesOwnTheirIdsAndSelectionIsControlled](../desktopTest/ChatSuggestionsTest.kt) на Desktop проверяет устранение повтора, выбор касанием и идентичность возвращённого объекта.

## SUG-02. Поиск с повтором

```kotlin
@Composable
fun SearchRetryPanelExample() {
    var failed by remember { mutableStateOf(true) }
    val link = CompletionItem("help", "Справка", "Ссылки",
        CompletionAction.Link("https://example.org/"), detail = "Открыть руководство")
    AuroraChatSuggestions(
        items = listOf(link),
        onChoose = { failed = true },
        failed = failed,
        onRetry = { failed = false },
    )
}
```

Нажмите «Повторить». Владелец сбросит флаг, появится ссылка с пояснением. Нажатие на ссылку в этом примере воспроизводит сбой. Для настоящего поиска запустите запрос в обработчике владельца, передайте `loading = true` и при завершении одновременно обновите данные, `loading` и `failed`.

| Состояние в [SuggestionPanel](../commonMain/AuroraChatSuggestions.kt) | Наблюдение |
| --- | --- |
| `loading = true` | Только сообщение загрузки, даже если есть ошибка или старые результаты. |
| `loading = false` и `failed = true` | Ошибка и действие повтора при наличии `onRetry`. Без обработчика остаётся только текст. |
| Оба флага сняты, `items = emptyList()` | Сообщение об отсутствии совпадений. |
| Оба флага сняты, есть пункты | Заголовки и действия. |

У панели локализованное имя. Заголовки имеют семантику заголовков, состояние выбора передаётся через `selected`, сообщения о состоянии через `LiveRegionMode.Polite`. Наведение и нажатие не добавляют контур.

## SUG-03. Вставка из редактора

```kotlin
@Composable
fun MentionPanelExample() {
    val state = remember { AgentChatState("team") }
    val source = remember {
        CompletionSource(setOf('@')) { query ->
            listOf("Ада", "Алекс").filter { it.startsWith(query.term, true) }.map {
                CompletionItem(it, it, "Люди", CompletionAction.Insert(it))
            }
        }
    }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId))
    }, services = ChatServices(completions = listOf(source)))
}
```

Введите `@а`, нажмите ↓ и Enter. В поле появится Алекс с завершающим пробелом. Фокус остаётся в поле. [ChatEditor](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) перед вставкой проверяет актуальность диапазона. При выборе `Link` он вставляет Markdown-ссылку, `Attach` добавляет вложение, `Custom` заменяет токен и передаёт владельцу `ChatAction.Completion`. Поиск запускается после 95 мс в [CompletionPopup](../../../../composer/agent-chat/commonMain/editor/Suggestions.kt). Смена запроса отменяет предыдущую операцию. Редактор скрывает варианты `Attach`, если у диалога отключены вложения. Отдельная панель показывает варианты, переданные владельцем.

Если истекло время ожидания самого провайдера, нажмите «Повторить». Повтор использует тот же запрос. При смене запроса или закрытии панели редактор отменяет поиск без показа ошибки. Desktop-тест [providerTimeoutAllowsRetryWithoutSending](../desktopTest/ChatSuggestionsTest.kt) сравнивает оба запроса и проверяет, что после повтора ↑ и Enter вставляют ссылку из последней группы.

[Suggestions.handle](../../../../composer/agent-chat/commonMain/editor/Suggestions.kt) получает нажатия без модификаторов. Стрелки вверх и вниз обходят строки циклически. Enter и цифровой Enter при отсутствии выбранного элемента поглощаются, запрос агенту не отправляется. Esc и нажатие вне окна закрывают подсказки. При композиции IME, Shift или других модификаторах владелец поля обрабатывает ввод отдельно. [editorNavigatesInVisibleGroupOrder](../desktopTest/ChatSuggestionsTest.kt) проверяет на Desktop совпадение визуального выбора и вставки при перемешанных группах.

В первом примере панель встроена в страницу, Tab и Shift+Tab проходят по доступным действиям, фокусируемую строку активирует стандартное действие [hoverAction](../../../../effects/hover-effect/commonMain/HoverEffect.kt). Циклический выбор стрелками и закрытие реализует редактор. Отдельный вызов не перехватывает клавиши родительского поля.

## SUG-04. Размер и прокрутка

```kotlin
@Composable
fun LongSuggestionPanelExample() {
    var index by remember { mutableIntStateOf(39) }
    val items = List(40) { CompletionItem("$it", "/$it", "Команды", CompletionAction.Custom("$it")) }
    AuroraChatSuggestions(items, { index = items.indexOf(it) }, Modifier.width(320.dp), selectedIndex = index)
}
```

Проверьте видимость последнего пункта. При внешнем изменении индекса [SuggestionPanel](../commonMain/AuroraChatSuggestions.kt) прокручивает список к выбранной строке, если она скрыта целиком или частично. Неверный индекс не запускает прокрутку. [retryAndScrollToControlledSelection](../desktopTest/ChatSuggestionsTest.kt) проверяет переход от ошибки к результатам и последней строке при нулевых длительностях.

Ширина панели составляет 334 dp в пределах родителя. Высота по содержимому до 352 dp, после чего список прокручивается. В стандартной теме панель и строки имеют внутренние поля по 8 dp, значок 18 dp, промежуток до текста 8 dp. Название и пояснение переносятся. Внешние поля задаёт владелец.

Редактор добавляет 4 dp снаружи. [ChatPopupPosition](../../../../composer/agent-chat/commonMain/ChatControls.kt) предпочитает место над кареткой, иначе пробует расположение под полем и ограничивает координаты окном. [popupTransition](../../../../motion/motion/commonMain/panel/Popup.kt) меняет прозрачность, масштаб и смещение при появлении. При закрытии редактор немедленно освобождает окно. [promptResize](../../../../motion/motion/commonMain/chat/PromptMotion.kt) изменяет размер от текущего кадра при смене состояния. При `AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)` в родительской теме появление окна и изменение размера происходят сразу. Для такой настройки импортируйте `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Позиционирование и IME описаны по исходникам, перечисленные тесты относятся к Desktop.

## Публичный API

[AuroraChatSuggestions(items, onChoose, modifier, selectedIndex, loading, failed, onRetry)](../commonMain/AuroraChatSuggestions.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `items` | Варианты в исходном порядке | `List<CompletionItem>` | Да | — |
| `onChoose` | Принимает выбранный объект до изменения внешнего состояния | `(CompletionItem) -> Unit` | Да | — |
| `modifier` | Положение и ограничения панели | `Modifier` | Нет | `Modifier` |
| `selectedIndex` | Активный пункт после группировки | `Int` | Нет | `0` |
| `loading` | Отображение состояния поиска | `Boolean` | Нет | `false` |
| `failed` | Сообщение об ошибке после загрузки | `Boolean` | Нет | `false` |
| `onRetry` | Обработчик повтора, отсутствие скрывает действие | `(() -> Unit)?` | Нет | `null` |
