# Потоковый текст

`AuroraStreamingText` показывает ответ агента по мере поступления. Для основной реплики выберите `StreamingTextPresentation.Response`. Для журнала промежуточных действий оставьте стандартный `Activity`, чтобы после завершения освободить место в ленте. Компонент находится в группе AI-chat, его идентификатор в каталоге — `streaming-text`.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraMotion

@Composable
fun ReadyStreamArticleExample() {
    AuroraStreamingText(
        text = "Отчёт **готов**.",
        streaming = false,
        presentation = StreamingTextPresentation.Response,
    )
}
```

Откройте пример в теме Aurora. На экране сразу виден весь ответ, слово «готов» выделено. Заголовка и кнопки сворачивания нет. Если убрать `presentation`, завершённый журнал при обычных настройках Motion сначала покажет сводку. Нажмите её, чтобы прочитать текст.

Передавайте в `text` **всю текущую версию**. Складывайте сетевые фрагменты в модели приложения, сохраняйте тот же экземпляр в композиции во время одного ответа и меняйте `streaming` на `false` вместе с последней версией. Для другой задачи можно обернуть вызов в `key(runId)`. [AuroraStreamingText](../commonMain/AuroraStreamingText.kt) не обращается к сети, не запускает таймер ответа и не вычисляет длительность операции.

## STREAM-01. Ответ словами без повторного проявления абзаца

```kotlin
@Composable
fun WordStreamArticleExample() {
    val versions = listOf(
        "План",
        "План **проверен**. Все три",
        "План **проверен**. Все три раздела готовы",
        "План **проверен**. Все три раздела готовы.",
        "Итог уточнён.",
    )
    var step by remember { mutableIntStateOf(0) }
    Column(Modifier.width(320.dp)) {
        AuroraStreamingText(
            text = versions[step],
            streaming = step < versions.lastIndex,
            presentation = StreamingTextPresentation.Response,
        )
        AuroraButton("Следующая версия", { step = (step + 1) % versions.size })
    }
}
```

Нажмите кнопку один раз. Слово «План» сохраняет цвет, новые слова проявляются на местах, которые уже заняли в текущей версии. Нажмите ещё раз до завершения перехода. Уже начавшееся проявление продолжается, следующая группа получает собственное время старта. Третье нажатие дописывает точку без повторной вспышки слова, четвёртое заменяет ответ готовым итогом.

[WordReveal.submit и revealResponseWords](../../../../motion/motion/commonMain/streaming/WordReveal.kt) работают по позициям **отображаемого** текста после форматирования. Это внутренний механизм Motion. Из приложения им управляют `text`, `streaming`, `presentation` и настройки темы.

| Обновление | Что происходит |
| --- | --- |
| Первый кадр или восстановленная история | Исходный текст виден сразу. Повтор той же версии не перезапускает переход. |
| Добавились слова | Текст измеряется с учётом всей версии. Маска прозрачности меняется на этапе рисования по контурам диапазонов. Новая ревизия или изменение ширины может перенести строки, само проявление геометрию не меняет. |
| Дописана часть слова или пунктуация | Конец диапазона продлевается с прежним временем начала. У уже проявившегося слова окончание видно сразу. |
| Большая порция | Для перехода рассматриваются последние 80 кодовых единиц UTF-16. Если граница проходит внутри слова, его остаток не начинает новое проявление. |
| Исправлен уже показанный префикс | Старые диапазоны сбрасываются. Исправление видно целиком. Для проверки замените в примере вторую версию на «Новая версия» при активном потоке. |
| Поток завершён или движение сокращено | Отображается вся доступная версия. Уже выведенные слова не требуют ожидания очереди. |

Чтобы приостановить выдачу, оставьте последнюю строку и `streaming = true`. Уже полученные слова закончат проявляться. Затем Motion ждёт новую версию без запроса кадров для слов. При возобновлении передайте накопленный ответ целиком. Повтор той же строки не запускает проявление снова. В журнале на время паузы сохраняется активный статус. [aPauseAndIdenticalPacketsDoNotReplayAlreadyVisibleWords](../commonTest/WordRevealTest.kt) проверяет диапазон нового слова после паузы и сброс при очистке.

При стандартном `fast` 140 мс проявление занимает 112 мс. Интервал между стартами до 28 мс сокращается для большой группы, чтобы запуск последнего слова уложился в 90 мс. Отдельный параметр `duration` эти времена не меняет. [WordRevealTest](../commonTest/WordRevealTest.kt) проверяет продолжение суффикса, половинную непрозрачность через 56 мс, ограничение задержки и замену префикса. Desktop-тест [aFormattedChunkIsLaidOutOnceWhileItsNewWordsFadeIn](../../../../composer/agent-chat/desktopTest/AutomaticMotionTest.kt) сверяет границы многострочного ответа в чате и пиксели старой и новой букв на 19 кадрах.

### Незаконченная разметка и ссылки

```kotlin
@Composable
fun LinkedStreamArticleExample() {
    var complete by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    Column {
        AuroraStreamingText(
            text = if (complete) "См. [отчёт](https://example.org/report)"
                else "См. [отчёт](https://exam",
            streaming = !complete,
            presentation = StreamingTextPresentation.Response,
            onLink = { address = it },
        )
        AuroraButton("Завершить ссылку", { complete = true })
        if (address.isNotEmpty()) BasicText(address)
    }
}
```

Нажмите «отчёт» до завершения. Адрес не появится. Завершите ссылку и нажмите её ещё раз. Под кнопкой отобразится адрес. Владелец решает, разрешено ли переходить по нему. Если убрать `onLink`, встроенная разметка не добавит действие открытия. При `markdown = false` видны исходные символы и встроенных ссылок нет.

[streamingMarkdownPreview](../commonMain/StreamingMarkdown.kt) временно дополняет незакрытые маркеры последней строки и скрывает неполный адрес. Внутри открытого ограждённого блока код остаётся исходным. При завершении временная правка снимается. [streamMarkup](../commonMain/StreamingMarkdown.kt) оформляет текст, представляет таблицы рядами с разделителями и показывает диаграммы как код. Строки добавлений и удалений в `diff` и `patch` получают цвета темы. Для сложного содержимого можно передать `content`.

[StreamingMarkdownTest](../commonTest/StreamingMarkdownTest.kt) проверяет неполное выделение в `fragmentsCanEndInsideMarkup`, сохранение адреса в `partialLinksNeverDispatchAndCompletedLinksKeepTheOriginalAddress`, цвета патча в `codeFencesAndColoredPatchesSurviveProgressiveParsing` и границы строк в `rowsKeepClippedStylesAndTheStreamIsNotSplitOnSoftWraps`. В примере со ссылкой замените незаконченный адрес на `https://example.org/(part)` без внешней закрывающей скобки Markdown. Подпись останется видна, действие появится только после следующей скобки. Проверка `incompleteDestinationsWithInnerParenthesesDoNotLeakIntoTheLabel` охватывает также экранированные скобки и адрес в угловых скобках. Ссылки в ячейках таблицы получают тот же обработчик. Проверка `tableLinksKeepTheirActionAndRangeAfterSplittingRows` сверяет адрес, границы подписи в строке и вариант без обработчика. Это проверки модели разметки. Фактический переход по адресу относится к коду приложения.

## STREAM-02. Журнал работы и возврат к началу

```kotlin
@Composable
fun ActivityStreamArticleExample() {
    var step by remember { mutableIntStateOf(0) }
    val lines = (1..16).joinToString("\n") { "Этап **$it** завершён" }
    Column(Modifier.width(320.dp)) {
        AuroraStreamingText(
            text = if (step == 0) "Этап **1** завершён" else lines,
            streaming = step < 2,
            activeLabel = "Проверяю сборку…",
            duration = 65.seconds,
        )
        AuroraButton("Следующий шаг", { step = (step + 1) % 3 })
    }
}
```

1. В режиме `Activity` отображаются [размышления агента](../../items/thinking/docs/Specification.md). Заголовок по умолчанию в русской теме — «Размышления». В этом примере его заменяет `activeLabel`.
2. Нажмите «Следующий шаг». В свёрнутом блоке видны две последние строки. [ReasoningBody](../../items/thinking/commonMain/ReasoningBody.kt) учитывает переносы по ширине. Нажмите на превью или заголовок, чтобы прочитать весь документ. Новые фрагменты проявляются и в раскрытом виде.
3. Нажмите ещё раз. Свёрнутое превью показывает начало документа. Открытый вручную текст остаётся раскрытым. Длительность 65 секунд даёт заголовок «Рассуждал 1 мин 5 с». Собственная подпись `summary` имеет приоритет. При отсутствии подписи и положительной конечной длительности заголовок сохраняется.

[theStreamFollowsThenFoldsAndReopensAtTheStart](../desktopTest/StreamingTextTest.kt) проверяет границы двух строк, положение начала и конца, добавление фрагмента, раскрытие с клавиатуры и касанием.

### Управление раскрытием из приложения

```kotlin
@Composable
fun ControlledStreamArticleExample() {
    var open by remember { mutableStateOf(true) }
    AuroraStreamingText(
        text = (1..18).joinToString("\n") { "Проверка $it" },
        streaming = false,
        expanded = open,
        onExpandedChange = { open = it },
        summary = "Ход проверки",
    )
}
```

Нажмите заголовок повторно до завершения движения. Высота и стрелка вернутся к исходному состоянию с текущего кадра. При внешнем управлении обработчик получает запрос на переключение. Чтобы изменить вид блока, обновите `expanded`. Во время работы действует тот же контракт.

Без внешнего состояния [AuroraStreamingText](../commonMain/AuroraStreamingText.kt) запоминает выбор пользователя и сразу сообщает о нём через `onExpandedChange`. Если выбора не было, завершение потока применяет `collapseOnComplete` и сообщает результат обработчику. Новый поток начинается со свёрнутого превью.

[reasoningProgress и reasoningViewport](../../../../motion/motion/commonMain/chat/ReasoningMotion.kt) синхронизируют размеры и стрелку. [openAndCloseText](../desktopTest/StreamingTextRecordingTest.kt) записывает кадры открытия и закрытия.

В чате [DisclosureTarget.hold и DisclosureViewport](../../../../motion/motion/commonMain/chat/DisclosureAnchor.kt) удерживают сводку у указателя при изменении высоты обратной ленты. Явная прокрутка пользователя прерывает удержание. У самостоятельной панели без такого родителя итоговое положение определяется вёрсткой экрана. Desktop-тест [messageUsesTheSameFormattedLogAndKeepsItsAnswer](../desktopTest/StreamingTextTest.kt) проверяет положение сводки после повторного раскрытия с допуском 1 px и сохранность текста ответа и черновика.

### Клавиатура и фокус

Tab и Shift+Tab перемещают фокус между действиями. Enter, цифровой Enter и пробел переключают блок при отпускании. [selectableDisclosure](../../../../composer/agent-chat/commonMain/messages/SelectableDisclosure.kt) отличает клик от выделения мышью. Клик сохраняет обычный контур. Прокруткой длинного документа управляет родитель.

### Геометрия, типографика и сокращённое движение

```kotlin
@Composable
fun ReducedStreamArticleExample() {
    AuroraTheme(
        themeMode = ThemeMode.AuroraDark,
        motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO),
    ) {
        ActivityStreamArticleExample()
    }
}
```

Пройдите три шага ещё раз. [streamReduced](../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) учитывает нулевую длительность `normal` в целых миллисекундах. Текст отображается сразу, статус не переливается, отсутствует поэтапное появление строк и слов. Выбор строк и раскрытие сохраняются.

Заголовок использует стиль `label`, подзаголовок — `bodySmall`. В стандартной настольной теме это 14/20 и 13/18 sp. Перед Markdown отведено 4 dp. В открытом документе отступы по 8 dp. Устаревшие `maxHeight` и `reserveHeight` сохранены для совместимости вызовов. Размер задают текст и родитель. Режим `Response` использует `body` без заголовка.

[multipleInstancesExternalStateReducedMotionAndTypography](../desktopTest/StreamingTextTest.kt) на Desktop проверяет независимые экземпляры, тёмную монохромную тему, изменённые интервалы, масштаб шрифта 1,2, ручное управление и режим исходника.

## Собственная отрисовка и интеграция с чатом

```kotlin
@Composable
fun CustomStreamArticleExample() {
    var added by remember { mutableStateOf(false) }
    Column {
        AuroraStreamingText(
            text = if (added) "Итог " + "🙂".repeat(32) else "Итог",
            streaming = true,
            markdown = false,
            presentation = StreamingTextPresentation.Response,
        ) { visible ->
            BasicText(visible)
        }
        AuroraButton("Изменить версию", { added = !added })
    }
}
```

Нажмите кнопку и повторите нажатие до окончания вывода. [streamedPrefix](../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) сглаживает добавление текста в обычном слоте и в `Activity`. Сокращение уже показанного текста заменяет его сразу. При `streaming = false` слот получает весь итог. Во время передачи незавершённая старшая половина символа UTF-16 в конце входной строки ждёт следующей версии. [interruptedRevisionsDoNotReplayThePreviousRun](../desktopTest/StreamingTextTest.kt) проверяет на Desktop промежуточные строки, замену текста, целостность пары и окончательный результат.

Чтобы проверить составные символы, замените в этом примере `"🙂".repeat(32)` на `"👩🏽‍💻".repeat(32)`. При разбиении уже полученной строки Motion показывает эмодзи с тоном кожи и соединителем целиком. [motionDoesNotSplitComposedCharactersInsideAReceivedChunk](../commonTest/WordRevealTest.kt) также проверяет комбинируемое ударение, знак клавиши и перевод строки CRLF. Если сам источник присылает базовый символ и модификатор в разных версиях, базовый символ может быть виден до поступления модификатора.

В режиме Activity слот применяется в раскрытом документе. В режиме Response слот заменяет встроенную отрисовку, включая выделение, обработку ссылок и стили. При `markdown = true` в него попадает строка с временными поправками разметки во время потока. При `markdown = false` передаётся текущий фрагмент без поправок. Для основного ответа с проявлением слов достаточно убрать слот из примера.

В [MessageContent](../../../../composer/agent-chat/commonMain/MessageBubble.kt) чат подключает [ReadDocument](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) с доступом к измерениям документа. Поэтому там даже при собственной разметке используется `WordReveal`. [ActivityStream](../../../../composer/agent-chat/commonMain/AgentActivity.kt) отдельно передаёт промежуточные действия в блоке размышлений. На время выделения промежуточный текст фиксируется. Сворачивание журнала оставляет основную реплику доступной.

В [галерее](Page.kt) начальная ширина ограничена 512 dp. Таймер примера, кнопка повтора и резерв пространства под неё принадлежат странице. [catalogStoryAndReplay](../desktopTest/StreamingTextTest.kt) проверяет неизменность селектора после повтора при ширине 320 и 1280 dp. Остальные интерактивные сценарии доступны в [Examples.kt](Examples.kt).

## Публичный API

[StreamingTextPresentation](../commonMain/AuroraStreamingText.kt) содержит два значения. `Activity` показывает статус и сворачиваемую историю. `Response` выводит реплику в потоке документа.

### [AuroraStreamingText(text, streaming, modifier, presentation, markdown, maxHeight, reserveHeight, duration, collapseOnComplete, expanded, onExpandedChange, activeLabel, summary, onLink, content)](../commonMain/AuroraStreamingText.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `text` | Вся текущая версия текста, включая ранее полученную часть | `String` | Да | — |
| `streaming` | Идёт передача. При завершении выводится итог | `Boolean` | Да | — |
| `modifier` | Внешнее оформление и ограничения | `Modifier` | Нет | `Modifier` |
| `presentation` | Журнал либо реплика | `StreamingTextPresentation` | Нет | `StreamingTextPresentation.Activity` |
| `markdown` | Подготовка промежуточной разметки и встроенное форматирование | `Boolean` | Нет | `true` |
| `maxHeight` | Сохранён для совместимости, не ограничивает документ | `Dp` | Нет | `208.dp` |
| `reserveHeight` | Сохранён для совместимости, не резервирует место | `Boolean` | Нет | `true` |
| `duration` | Длительность работы для итоговой подписи журнала | `Duration` | Нет | `Duration.ZERO` |
| `collapseOnComplete` | Сворачивает после завершения, если пользователь не выбрал состояние | `Boolean` | Нет | `true` |
| `expanded` | Внешнее состояние размышлений. При `null` выбор локальный | `Boolean?` | Нет | `null` |
| `onExpandedChange` | Запрос нового состояния журнала или уведомление о локальном выборе | `((Boolean) -> Unit)?` | Нет | `null` |
| `activeLabel` | Собственная подпись во время работы | `String?` | Нет | `null` |
| `summary` | Собственная итоговая подпись вместо рассчитанной по времени | `String?` | Нет | `null` |
| `onLink` | Получатель адреса при выборе ссылки во встроенном Markdown | `((String) -> Unit)?` | Нет | `null` |
| `content` | Собственный способ отрисовки текущей строки или документа | `(@Composable (String) -> Unit)?` | Нет | `null` |
