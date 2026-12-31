# Размышления агента

`AuroraThinking` показывает подготовленное приложением описание хода работы. Используйте блок, чтобы оставить в истории короткое пояснение и дать читателю раскрыть полный текст. Для обычной реплики в ленте подходит [AuroraStreamingText](../../../streaming_text/docs/Specification.md) в режиме `Response`.

```kotlin
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking

@Composable
fun ThinkingPlanExample() {
    AuroraThinking(
        "Заметки уже загружены в приложение. Для текущего списка подойдёт локальная фильтрация " +
            "с обновлением при вводе. Обработку запроса вынесу в небольшую функцию, чтобы отдельно " +
            "проверить крайние случаи.",
        Modifier.width(320.dp),
    )
}
```

В примере используется текст демонстрации поиска по заметкам. Нажмите первые строки плана, затем заголовок `Thinking`. [AuroraThinking](../commonMain/AuroraThinking.kt) сначала показывает до двух строк и запоминает раскрытие локально. Для пустого `text` остаётся заголовок без действия раскрытия. Блок не запрашивает данные у модели.

## Состав

- [Строка вызова](../../tool_call/docs/Specification.md) служит заголовком размышления. После завершения потока она позволяет раскрыть текст, если он есть.
- [Потоковый текст](../../../streaming_text/docs/Specification.md) показывает новые фрагменты под заголовком, пока `streaming = true`.

## THK-01. Управляемый документ

```kotlin
@Composable
fun ControlledThinkingExample() {
    var open by remember { mutableStateOf(false) }
    AuroraThinking(
        text = "Проверяю **поиск**.\nСохраняю сортировку.\nПроверяю пустую папку.",
        title = "Thinking · Проверка",
        expanded = open,
        onExpandedChange = { open = it },
    )
}
```

Откройте превью и нажмите заголовок до окончания движения. Стрелка и высота изменят направление с текущего кадра. Открытый документ можно выделять. Нажатие на его текст не сворачивает блок. Для закрытия используйте заголовок.

При `expanded = null` [AuroraThinking](../commonMain/AuroraThinking.kt) сначала обновляет локальное состояние и затем передаёт новое значение в `onExpandedChange`. При явном `expanded` владелец получает запрос и сам обновляет состояние. Оставьте `expanded = false` и уберите обработчик. Попытка открыть превью не изменит его. Значение `markdown = false` покажет звёздочки и другие маркеры как обычные символы.

[ReasoningBody](../commonMain/ReasoningBody.kt) сохраняет единственный документ. Для Markdown используется [ReadDocument](../../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) с поддержкой ссылок и измеренных блоков. За диаграммы отвечает `services.diagrams`. Действия, например `ChatAction.OpenLink`, получает владелец через `onAction`. Встроенного открытия внешнего ресурса по умолчанию нет. Для обычного текста используется выделяемый `BasicText`.

Desktop-тест [previewAndTitleToggleOneDocument](../desktopTest/ThinkingTest.kt) проверяет рост высоты, одну копию отформатированного текста и возврат к исходной высоте. [controlledExpansionRetainsPlainSource](../desktopTest/ThinkingTest.kt) проверяет запрос без автоматического раскрытия и сохранение исходной разметки.

## THK-02. От поступающего текста к превью

```kotlin
@Composable
fun StreamingThinkingExample() {
    var streaming by remember { mutableStateOf(true) }
    val start = "Поиск сохраняет выбранный порядок заметок."
    Column {
        AuroraThinking(
            text = if (streaming) start else start + " Пустая папка и отсутствие совпадений теперь различаются.",
            title = "Thinking · Итог проверки",
            streaming = streaming,
        )
        AuroraButton(if (streaming) "Завершить" else "Повторить", { streaming = !streaming })
    }
}
```

Нажмите «Завершить». Под прежним заголовком появится превью полной версии. Пример управляет сменой текста вручную. В приложении передавайте всю накопленную строку на каждом обновлении. Передайте `streaming = false` с итоговой версией. Признак раскрытия определяет вид готового документа, а не доступность потока.

[ThinkingItem](../commonMain/AuroraThinking.kt) выводит один [ToolCallItem](../../tool_call/commonMain/AuroraToolCall.kt) на протяжении всего потока. Пока текст поступает, заголовок сообщает о работе, место под стрелку уже выделено, действие раскрытия недоступно. При завершении с непустым текстом стрелка появляется при наведении или клавиатурном фокусе на компьютере. В сенсорной раскладке она видна сразу. Повтор запуска в том же экземпляре сохраняет локальный выбор раскрытия. Для независимой задачи оберните вызов в `key(taskId)`.

[StreamingThought](../commonMain/AuroraThinking.kt) использует [AuroraStreamingText](../../../streaming_text/commonMain/AuroraStreamingText.kt) в режиме `Response`. Начало строки совпадает с началом готового превью. Для проверки вставьте в `start` несколько строк с общей высотой больше 180 dp. [streamContentMotion и streamEdges](../../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) оставят видимым конец текста и приглушат верхний край. После завершения закрытое превью снова показывает начало. Если выделить часть текста во время поступления данных, новые порции будут ожидать снятия выделения или завершения потока. Для итогового документа создаётся отдельное состояние выделения.

В Desktop-тестах [finishingStreamKeepsHeadingAndOneCopyOfText](../desktopTest/ThinkingTest.kt) проверяет единственность итоговых заголовка и текста, а [streamAndPreviewKeepTheSameWrappedTitleAndTextOrigin](../desktopTest/ThinkingTest.kt) сверяет границы многострочного заголовка и начало первой строки при отключённом движении для Markdown и обычного текста.

## THK-03. Фокус и движение

Во втором примере перейдите к заголовку клавишей Tab. Enter, цифровой Enter или пробел переключают раскрытие на компьютере при отпускании. Свёрнутое превью также доступно как действие открытия. Shift+Tab перемещает фокус назад. Перетаскивание мышью по тексту выделяет фрагмент. Клик не добавляет рамку фокуса. См. [selectableDisclosure](../../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) и [ToolCallItem](../../tool_call/commonMain/AuroraToolCall.kt). Компонент не запрашивает принудительного возврата фокуса после исчезновения действия превью. [draggingPreviewDoesNotOpenItAndAKeyboardReversalKeepsItsAnchor](../desktopTest/ThinkingTest.kt) на Desktop проверяет отсутствие вызова при протягивании мышью, прерывание движения цифровым Enter после пробела и возврат к исходным границам.

[reasoningProgress и reasoningViewport](../../../../../motion/motion/commonMain/chat/ReasoningMotion.kt) синхронизируют высоту, отступы и изменение стиля текста. В обычной теме переход занимает 220 мс. При нулевой длительности `Aurora.motion.normal` устанавливается конечное состояние. При раскрытии учитывается реальная высота документа с блоками кода и таблицами. Поворот стрелки синхронизирован через [workArrow](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt).

Блок занимает доступную ширину. От начала блока до иконки отводится 18 dp на компьютере и 40 dp на сенсорном экране. Текст заголовка и превью начинается ещё через 22 dp с учётом иконки и промежутка. Справа от текста остаётся 8 dp. Внутренние отступы открытого документа 8 dp. В превью используется меньший текст, заголовок остаётся над ним. Внешние интервалы задаёт родитель. Платформенные различия описаны по обработчикам. Для проверки локализованных вариантов откройте [примеры](Examples.kt).

## Публичный API

[AuroraThinking(text, modifier, title, streaming, markdown, expanded, onExpandedChange, services, onAction)](../commonMain/AuroraThinking.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `text` | Накопленная версия пояснения | `String` | Да | — |
| `modifier` | Ограничения и внешнее оформление блока | `Modifier` | Нет | `Modifier` |
| `title` | Видимый заголовок в потоке и после завершения | `String` | Нет | `"Thinking"` |
| `streaming` | Передача текста продолжается | `Boolean` | Нет | `false` |
| `markdown` | Встроенное оформление Markdown | `Boolean` | Нет | `true` |
| `expanded` | Раскрытие готового текста. При `null` хранится локально | `Boolean?` | Нет | `null` |
| `onExpandedChange` | Получает запрос раскрытия или закрытия | `((Boolean) -> Unit)?` | Нет | `null` |
| `services` | Дополнительные службы отображения документа | `ChatServices` | Нет | `ChatServices()` |
| `onAction` | Принимает действия документа | `(ChatAction) -> Unit` | Нет | `{}` |
