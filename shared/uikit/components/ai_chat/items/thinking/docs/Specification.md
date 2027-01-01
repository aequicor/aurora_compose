# Размышления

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

В примере используется текст демонстрации поиска по заметкам. Нажмите первые строки плана, затем заголовок «Размышления». [AuroraThinking](../commonMain/AuroraThinking.kt) сначала показывает до двух строк и запоминает раскрытие локально. Для пустого `text` остаётся заголовок без действия раскрытия. Строки без текста и строки из одних пробелов не занимают место в превью. Во время передачи остаются последние две непустые строки, после завершения видны первые две. Раскрытие возвращает исходные абзацы. Блок не запрашивает данные у модели.

## Состав

- [Строка вызова](../../tool_call/docs/Specification.md) служит заголовком размышления. Она позволяет раскрыть текст с первой непустой версии.
- [Потоковый текст](../../../streaming_text/docs/Specification.md) использует тот же блок в режиме `Activity`.

В [результате инструмента](../../../tool_result/docs/Specification.md) для `ToolKind.Think` всегда показана одна строка «Размышления» с иконкой. При раскрытии на месте двухстрочного превью появляется полный текст без дополнительной шапки. Переключатель остаётся на месте. У самостоятельного `AuroraThinking` можно задать собственный заголовок через `title`.

## THK-01. Управляемый документ

```kotlin
@Composable
fun ControlledThinkingExample() {
    var open by remember { mutableStateOf(false) }
    AuroraThinking(
        text = "Проверяю **поиск**.\nСохраняю сортировку.\nПроверяю пустую папку.",
        title = "Проверка",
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

Откройте «Анимация» и выберите «Завершение потока». В начале видны последние две строки. Нажмите «Пуск» или выберите кадр в раскадровке. График «Последние строки» показывает затухание превью, а «Первые строки» — ход появления слов в начале текста. В последнем кадре видны первые две непустые строки. Перейдите к началу или нажмите «Повторить», чтобы посмотреть переход ещё раз.

[Запись перехода](../desktopTest/AiChatThinkingRecordingTest.kt) содержит кадры обеих тем. [ThinkingCompletion](../../../../../motion/motion/commonMain/chat/ThinkingCompletion.kt) применяет записанные значения к текущему тексту. В [ThinkingStoryboardTest](../desktopTest/ThinkingStoryboardTest.kt) проверяются начало, середина, конец, обратная перемотка и пауза.

```kotlin
@Composable
fun StreamingThinkingExample() {
    var streaming by remember { mutableStateOf(true) }
    val start = "Поиск сохраняет выбранный порядок заметок."
    Column {
        AuroraThinking(
            text = if (streaming) start else start + " Пустая папка и отсутствие совпадений теперь различаются.",
            streaming = streaming,
        )
        AuroraButton(if (streaming) "Завершить" else "Повторить", { streaming = !streaming })
    }
}
```

Увеличьте начальный текст до четырёх строк. Во время передачи видны две последние строки с учётом переносов по ширине. Раскройте заголовок или подзаголовок. Все полученные строки доступны сразу, новые фрагменты продолжают появляться в конце. Нажмите «Завершить». Если блок открыт, весь текст останется на экране. Если он свёрнут, последние строки плавно исчезнут, а первые две непустые строки проявятся по словам. Это происходит один раз при завершении передачи. Уже готовый ответ сразу показывает начало. Если раскрыть блок или начать новую передачу, повторное появление прервётся. Передавайте накопленную строку целиком, включая итоговую версию.

[ThinkingItem](../commonMain/AuroraThinking.kt) сохраняет один [ToolCallItem](../../tool_call/commonMain/AuroraToolCall.kt). Во время передачи заголовок сообщает о работе. На компьютере стрелка видна при наведении и клавиатурном фокусе, на сенсорном экране — сразу. Для независимой задачи используйте `key(taskId)`.

[ReasoningBody](../commonMain/ReasoningBody.kt) использует [streamedPrefix](../../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) и [revealResponseWords](../../../../../motion/motion/commonMain/streaming/WordReveal.kt). Выделение временно фиксирует видимый текст до снятия выделения или завершения передачи. При отключённом движении новые фрагменты видны сразу.

[thinkingPreview](../../../../../motion/motion/commonMain/chat/ThinkingCompletion.kt) сохраняет последние видимые строки до конца затухания. Первые строки используют тот же [WordReveal](../../../../../motion/motion/commonMain/streaming/WordReveal.kt), что и входящие слова. Текст измеряется до появления, поэтому слова не меняют переносы по ходу перехода. [ThinkingCompletionTest](../desktopTest/ThinkingCompletionTest.kt) проверяет обе темы, обычную и ленивую ленту, порядок появления строк, неизменность границ и раскрытие во время перехода.

В Desktop-тестах [finishingStreamKeepsHeadingAndOneCopyOfText](../desktopTest/ThinkingTest.kt) проверяет единственность итоговых заголовка и текста, а [streamAndPreviewKeepTheSameWrappedTitleAndTextOrigin](../desktopTest/ThinkingTest.kt) сверяет положение длинного заголовка и начало первой строки при отключённом движении для Markdown и обычного текста.

В ленте чата [LazyThinkingPreview](../commonMain/LazyThinkingPreview.kt) берёт две непустые строки из текстовых блоков `ToolContent.Text` и `ToolContent.Markdown`. Если длинный абзац переносится, [reasoningViewport](../../../../../motion/motion/commonMain/chat/ReasoningMotion.kt) оставляет видимыми две строки с нужного края. При раскрытии заголовок сохраняется, а фрагменты документа занимают место превью.

[ThinkingPreviewSourceTest](../commonTest/ThinkingPreviewSourceTest.kt) проверяет выбор строк из нескольких блоков и ограничение объёма текста для превью. В Desktop-тесте [lazyPreviewTracksTheStreamAndKeepsTheSameHeight](../desktopTest/ThinkingTest.kt) проверяются нажатие, смена строк после завершения и границы превью для документа из 100 000 строк.

В [ленивой ленте](../../../tool_result/commonMain/AuroraToolResult.kt) превью и открытые текстовые фрагменты используют [AuroraStreamingText](../../../streaming_text/commonMain/AuroraStreamingText.kt) в режиме `Response`. Переключение последних и первых строк выполняет общий [ReasoningBody](../commonMain/ReasoningBody.kt). На Desktop [lazyThinkingHasOneLocalizedTitleAndNoSecondHeader](../desktopTest/ThinkingTest.kt) проверяет русскую подпись, переход от обычного текста к Markdown и отсутствие второй шапки при повторном сворачивании.

## THK-03. Фокус и движение

Во втором примере перейдите к заголовку клавишей Tab. Enter, цифровой Enter или пробел переключают раскрытие на компьютере при отпускании. Свёрнутое превью также доступно как действие открытия. Shift+Tab перемещает фокус назад. Перетаскивание мышью по тексту выделяет фрагмент. Клик не добавляет рамку фокуса. См. [selectableDisclosure](../../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) и [ToolCallItem](../../tool_call/commonMain/AuroraToolCall.kt). Компонент не запрашивает принудительного возврата фокуса после исчезновения действия превью. [draggingPreviewDoesNotOpenItAndAKeyboardReversalKeepsItsAnchor](../desktopTest/ThinkingTest.kt) на Desktop проверяет отсутствие вызова при протягивании мышью, прерывание движения цифровым Enter после пробела и возврат к исходным границам.

[reasoningProgress и reasoningViewport](../../../../../motion/motion/commonMain/chat/ReasoningMotion.kt) синхронизируют высоту, отступы и изменение стиля текста. В обычной теме переход занимает 220 мс. При нулевой длительности `Aurora.motion.normal` устанавливается конечное состояние. При раскрытии учитывается реальная высота документа с блоками кода и таблицами. Поворот стрелки синхронизирован через [workArrow](../../../../../motion/motion/commonMain/chat/ToolHoverMotion.kt).

Блок занимает доступную ширину. От начала блока до иконки отводится 18 dp на компьютере и 40 dp на сенсорном экране. Текст заголовка и превью начинается ещё через 22 dp с учётом иконки и промежутка. Справа от текста остаётся 8 dp. Внутренние отступы открытого документа 8 dp. В превью используется меньший текст, заголовок остаётся над ним. Внешние интервалы задаёт родитель. Платформенные различия описаны по обработчикам. Для проверки локализованных вариантов откройте [примеры](Examples.kt).

## THK-04. Переход от превью к абзацу

Раскройте завершённое размышление с коротким абзацем Markdown. В течение 220 мс одна и та же надпись меняет размер, цвет и положение. Начало текста относительно панели переходит с 22 до 8 dp. Отступы сверху, справа и снизу растут с нуля до 8 dp. Стрелка, панель и высота занимают одну шкалу времени. В середине перехода видны все буквы, без второго контура или пустого кадра.

Нажмите ещё раз до завершения. Движение продолжается с видимой позиции. У потока, кода, таблиц и документа с разными переносами сохранены отдельные измерения превью и полного содержимого. Их строки не должны накладываться. В режиме сокращённого движения размеры принимают конечные значения сразу.

Сопоставьте сценарии `wide` и `markdown` в [парном тесте](../../../../../composer/agent-chat/desktopTest/PairedMotionCaptureTest.kt). На каждом кадре проверяются положение следующего сообщения, стрелка и видимый текст.

## Публичный API

[AuroraThinking(text, modifier, title, streaming, markdown, expanded, onExpandedChange, services, onAction)](../commonMain/AuroraThinking.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `text` | Накопленная версия пояснения | `String` | Да | — |
| `modifier` | Ограничения и внешнее оформление блока | `Modifier` | Нет | `Modifier` |
| `title` | Видимый заголовок в потоке и после завершения | `String` | Нет | `S.ChatToolReason.text` |
| `streaming` | Передача текста продолжается | `Boolean` | Нет | `false` |
| `markdown` | Встроенное оформление Markdown | `Boolean` | Нет | `true` |
| `expanded` | Раскрытие во время и после передачи. При `null` хранится локально | `Boolean?` | Нет | `null` |
| `onExpandedChange` | Получает запрос раскрытия или закрытия | `((Boolean) -> Unit)?` | Нет | `null` |
| `services` | Дополнительные службы отображения документа | `ChatServices` | Нет | `ChatServices()` |
| `onAction` | Принимает действия документа | `(ChatAction) -> Unit` | Нет | `{}` |
