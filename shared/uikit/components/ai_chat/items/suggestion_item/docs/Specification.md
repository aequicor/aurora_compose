# Строка подсказки

`AuroraSuggestionItem` показывает один вариант вставки, ссылку, файл или команду. Используйте его, если список и навигация принадлежат вашему экрану. Для группировки и прокрутки к активному пункту используйте [AuroraChatSuggestions](../../../chat_suggestions/docs/Specification.md), а для поиска у каретки — [AuroraPromptComposer](../../../prompt_composer/docs/Specification.md).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.ChatFile
import ru.aequicor.uikit.chat.CompletionAction
import ru.aequicor.uikit.chat.CompletionItem
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem

@Composable
fun CommandSuggestionRow() {
    val item = CompletionItem("review", "/review", "Команды", CompletionAction.Custom("review"))
    var selected by remember { mutableStateOf(false) }
    AuroraSuggestionItem(item, onChoose = { selected = !selected }, selected = selected)
}
```

Нажмите `/review`. В примере строка получит заливку. Повторное нажатие снимет выделение. Сам компонент не запускает команду и не изменяет редактор.

## SGI-01. Получение исходного варианта

```kotlin
@Composable
fun InsertSuggestionRow() {
    var result by remember { mutableStateOf("") }
    val item = CompletionItem("name", "Ада", "Люди", CompletionAction.Insert("Ада"), result.takeIf { it.isNotEmpty() })
    AuroraSuggestionItem(item, onChoose = { chosen ->
        val insert = chosen.action as? CompletionAction.Insert
        if (insert != null) result = "Выбрано имя " + insert.text
    })
}
```

Нажмите имя. Появится пояснение, а подсветка выбора останется выключенной. [AuroraSuggestionItem](../commonMain/AuroraSuggestionItem.kt) передаёт целиком тот же объект, который получил от родителя. Обработчик вызывается один раз при активации и решает, как изменить состояние. Ссылка, файл или команда автоматически не открываются.

| Действие из [CompletionAction](../../../../../composer/agent-chat/commonMain/Completions.kt) | Значок | Что делает встроенный редактор |
| --- | --- | --- |
| `Insert` | Текст | Заменяет текущий токен предложенным текстом. |
| `Link` | Ссылка | Формирует ссылку Markdown с названием варианта. |
| `Attach` | Скрепка | Убирает токен и добавляет файл в черновик. |
| `Custom` | Искры | Подставляет замену и передаёт приложению `ChatAction.Completion`. |

Последний столбец относится к [ChatEditor](../../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) и `insertInto`. Отдельной строке достаточно `item` и `onChoose`. [allActionKindsRetainIdentityWhenTheRowIsReused](../desktopTest/SuggestionItemTest.kt) проверяет на Desktop, что после смены типа операции возвращается текущий объект и категория не дублируется в строке.

## SGI-02. Выбор, фокус и пояснение

В первом примере замените `onChoose = { selected = !selected }` на `onChoose = {}`. Перейдите к строке клавишей Tab и нажмите Enter. Фокусировка и активация не меняют `selected`. Установите `selected = true` извне. Появится заливка и состояние выбора станет доступным средствам чтения с экрана. Компонент не запрашивает фокус.

[hoverEffect](../../../../../effects/hover-effect/commonMain/HoverEffect.kt) использует заливку наведения из текущей палитры. [auroraClickable](../../../../../../../uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/primitives/AuroraIndication.kt) принимает активацию. [surfacePress](../../../../../motion/motion/commonMain/press/Press.kt) слегка сжимает поверхность при нажатии и возвращает её при отпускании. Название и пояснение принадлежат одной кнопке, значок декоративный. Клик и касание не добавляют рамку. С клавиатуры Tab и Shift+Tab переводят фокус, Enter и пробел активируют кнопку. В раскрытой панели редактора стрелки, Enter и Esc обрабатывает [Suggestions.handle](../../../../../composer/agent-chat/commonMain/editor/Suggestions.kt) без передачи фокуса из поля.

Desktop-тест [selectionAndFocusAreIndependent](../desktopTest/SuggestionItemTest.kt) проверяет мышь, Enter, касание, независимое обновление выбора и фокус при изменённых отступах и нулевых длительностях. [editorNavigatesInVisibleGroupOrder](../../../chat_suggestions/desktopTest/ChatSuggestionsTest.kt) проверяет выбор стрелкой и вставку с сохранением фокуса в редакторе.

## SGI-03. Перенос текста и высота

```kotlin
@Composable
fun FileSuggestionRow() {
    val file = ChatFile("guide", "Руководство по настройке приложения.md", "text/markdown")
    var details by remember { mutableStateOf(true) }
    val item = CompletionItem(file.id, file.name, "Проект", CompletionAction.Attach(file),
        detail = if (details) "Документация для Android и Desktop" else null)
    AuroraSuggestionItem(item, { details = !details }, modifier = Modifier.width(240.dp))
}
```

Убедитесь, что обе подписи переносятся рядом со значком. При добавлении пояснения значок остаётся у первой строки названия. Это проверяет Desktop-тест [detailDoesNotMoveTheFirstLineIcon](../desktopTest/SuggestionItemTest.kt). Нажмите строку. Пояснение исчезнет, название останется целым. В [SuggestionPanel](../../../chat_suggestions/commonMain/AuroraChatSuggestions.kt) заголовок категории расположен отдельно перед первым элементом группы. Для одинаковых идентификаторов в разных категориях учитывается пара категории и идентификатора.

В стандартной теме [строка](../commonMain/AuroraSuggestionItem.kt) занимает доступную ширину с внутренними отступами 8 dp. Между значком 18 dp и текстом ещё 8 dp. Одна строка названия обычно занимает 36 dp вместе с отступами. На сенсорном экране минимум 48 dp. Пояснение и переносы увеличивают высоту. Собственной прокрутки нет, внешний отступ задаёт родитель. [promptResize](../../../../../motion/motion/commonMain/chat/PromptMotion.kt) плавно меняет размер. При нулевой длительности `Aurora.motion.normal` размер меняется сразу, при нулевой `fast` отключается плавная смена заливки. Сенсорная раскладка описана по обработчикам. Дополнительные примеры есть в [галерее](Examples.kt).

## Публичный API

[AuroraSuggestionItem(item, onChoose, modifier, selected)](../commonMain/AuroraSuggestionItem.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `item` | Подсказка с идентификатором, названием, категорией, действием и пояснением | `CompletionItem` | Да | — |
| `onChoose` | Принимает текущий вариант при активации | `(CompletionItem) -> Unit` | Да | — |
| `modifier` | Ограничения и внешнее оформление | `Modifier` | Нет | `Modifier` |
| `selected` | Управляет выделением и семантикой выбора независимо от фокуса | `Boolean` | Нет | `false` |
