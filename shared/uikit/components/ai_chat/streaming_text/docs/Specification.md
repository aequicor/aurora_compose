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
            maxHeight = 180.dp,
        )
        AuroraButton("Следующий шаг", { step = (step + 1) % 3 })
    }
}
```

1. При первом показе статус доступен как `LiveRegionMode.Polite`. Под ним отведено 180 dp даже для одной строки. Статус не является кнопкой. Укажите `reserveHeight = false`, чтобы область росла по содержимому до предела.
2. Нажмите «Следующий шаг» и дождитесь последней строки. [streamContentMotion](../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) сдвигает измеренный текст к концу. Ручная прокрутка журнала на этом этапе отключена. Попробуйте колесо над областью и проверьте, что виден последний этап.
3. Нажмите снова. По умолчанию журнал сворачивается, оставляя в русской локали сводку «Рассуждал 1 мин 5 с». Во время закрытия остаётся виден конец журнала. Для собственного заголовка добавьте `summary = "Сборка проверена"`. Функция [streamSummary](../commonMain/AuroraStreamingText.kt) округляет положительную конечную длительность до ближайшей секунды. При нулевой, отрицательной или бесконечной длительности время отсутствует.
4. Откройте сводку. Чтение начинается с первой строки, теперь доступны колесо, касание и клавиатура. Прокрутите вниз, закройте и снова откройте. Прежнее смещение не восстанавливается. Третье нажатие «Следующий шаг» начинает новый цикл.

[theStreamFollowsThenFoldsAndReopensAtTheStart](../desktopTest/StreamingTextTest.kt) проверяет на Desktop высоту области, отсутствие ручного сдвига во время работы, положение строк в начале закрытия, текст сводки и возврат к началу после Enter и касания.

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
        maxHeight = 120.dp,
        summary = "Ход проверки",
    )
}
```

Нажмите сводку дважды с коротким интервалом. Высота и прозрачность разворачиваются от текущего кадра, стрелка возвращается к открытому положению. Замените обработчик на `onExpandedChange = {}`. Кнопка продолжает запрашивать изменение, но содержимое останется открытым до изменения `open` владельцем.

| Условие в [AuroraStreamingText](../commonMain/AuroraStreamingText.kt) | Кто выбирает состояние и когда вызывается обработчик |
| --- | --- |
| `streaming = true` | Журнал открыт даже при `expanded = false`. Переключателя нет. |
| `expanded = null` | Внутреннее состояние создаётся заново при смене `streaming`. После завершения при обычном движении открытие равно `!collapseOnComplete`. При первоначальном показе уже готового журнала автоматического события нет. |
| Переход от работы к завершению с внутренним состоянием | Эффект уведомляет `onExpandedChange` о выбранном открытии. Обработчик не ждёт окончания анимации. Смена только `collapseOnComplete` не переопределяет уже сделанный выбор. |
| Задано `expanded` | По завершении видно значение владельца без автоматического обратного вызова. Активация передаёт противоположное значение. Если обработчика нет, пользователь не меняет внешнее состояние. |
| Активация с внутренним состоянием | Сначала меняется локальное значение, затем передаётся новое значение обработчику. |

[streamDisclosure и StreamReveal](../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) в обычной теме открывают область за 220 мс и закрывают за 140 мс. Видимая высота и непрозрачность меняются вместе, смещение достигает 4 dp. Стрелка поворачивается на 180° по пружине. При полном закрытии область удаляется из композиции. [openAndCloseText](../desktopTest/StreamingTextRecordingTest.kt) записывает нажатия и отпускания, высоту и промежуточные кадры. Запись сама по себе не проверяет все способы ввода.

В чате [DisclosureTarget.hold и DisclosureViewport](../../../../motion/motion/commonMain/chat/DisclosureAnchor.kt) удерживают сводку у указателя при изменении высоты обратной ленты. Явная прокрутка пользователя прерывает удержание. У самостоятельной панели без такого родителя итоговое положение определяется вёрсткой экрана. Desktop-тест [messageUsesTheSameFormattedLogAndKeepsItsAnswer](../desktopTest/StreamingTextTest.kt) проверяет положение сводки после повторного раскрытия с допуском 1 px и сохранность текста ответа и черновика.

### Клавиатура и фокус

В предыдущем примере выделите сводку клавишей Tab. Shift+Tab возвращает фокус к предыдущему доступному действию. [Обработчик keyboard и функция activate](../commonMain/AuroraStreamingText.kt) работают на кнопке готового журнала.

| Действие | Результат |
| --- | --- |
| Enter, цифровой Enter, пробел | Одно переключение при отпускании. Повтор нажатия до отпускания не запускает новые переключения. |
| ↑ или ↓ | Прокрутка открытого длинного журнала на четверть высоты окна чтения. |
| Page Up или Page Down | Прокрутка на одну высоту окна чтения. |
| Home или End | Переход к первой или последней доступной позиции. |
| Ctrl, Alt или Meta с клавишей, Esc, прокрутка короткого либо закрытого журнала | Собственный обработчик пропускает событие дальше. Esc не закрывает журнал. |

Сводка имеет роль кнопки и сообщает о раскрытии. При активации вне сенсорной раскладки запрашивается фокус сводки. В сенсорной раскладке принудительного запроса нет. [AuroraIndication](../../../../../src/commonMain/kotlin/ru/aequicor/uikit/primitives/AuroraIndication.kt) использует настройку клавиатурного фокуса темы. Щелчок не добавляет рамку. Наведение усиливает цвет подписи и стрелки. [theStreamFollowsThenFoldsAndReopensAtTheStart](../desktopTest/StreamingTextTest.kt) проверяет фокус на Desktop после закрытия пробелом. Остальные сочетания описаны по обработчику.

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

Пройдите три шага ещё раз. [streamReduced](../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) учитывает нулевую длительность `normal` в целых миллисекундах. Текст отображается сразу, статус не переливается, отсутствует поэтапное появление строк и слов. При внутреннем управлении готовый журнал изначально раскрыт. Внешний `expanded = false` по-прежнему закрывает его. Пользователь может переключать сводку без плавного перехода.

| Элемент | Стандартная геометрия |
| --- | --- |
| `Activity` | Доступная ширина родителя. Заголовок от 28 dp, в сенсорной раскладке от 48 dp. Стрелка 14 dp с промежутком 6 dp. Длинная подпись переносится. |
| Окно журнала | До 208 dp без заголовка, в первом примере журнала 180 dp. Для `Activity` допускается конечный `maxHeight` от 0 dp. Ноль оставляет заголовок без видимой области текста. Ограничения родителя действуют всегда. |
| Строки | Отступы списка по вертикали 8 dp, справа 4 dp. В строке 6 dp по бокам и 4 dp по вертикали. Между строками 2 dp. [streamRows](../commonMain/StreamingMarkdown.kt) пропускает пустые строки и сохраняет оформление при переносах текста. |
| Края прокручиваемого журнала | [streamEdges](../../../../motion/motion/commonMain/streaming/StreamingMotion.kt) смягчает верх при слежении и оба края при чтении. Ширина полосы до 12 dp и не больше половины высоты. |
| `Response` | Размер задают документ и родитель. Собственного предела высоты, сводки и прокрутки журнала нет. Для длинной реплики прокрутку организует внешний экран. |

У журнала используется `Aurora.typography.label`, у ответа `Aurora.typography.body`. Обычный текст можно выделять. Внешние отступы задайте через `modifier`. [multipleInstancesExternalStateReducedMotionAndTypography](../desktopTest/StreamingTextTest.kt) на Desktop проверяет независимые экземпляры, тёмную монохромную тему, изменённые интервалы, масштаб шрифта 1,2, ручное управление и режим исходника.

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

Слот заменяет встроенную отрисовку, включая выделение, обработку ссылок и стили. При `markdown = true` в него попадает строка с временными поправками разметки во время потока. При `markdown = false` передаётся текущий фрагмент без поправок. Для основного ответа с проявлением слов достаточно убрать слот из примера.

В [MessageContent](../../../../composer/agent-chat/commonMain/MessageBubble.kt) чат подключает [ReadDocument](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) с доступом к измерениям документа. Поэтому там даже при собственной разметке используется `WordReveal`. [ActivityStream](../../../../composer/agent-chat/commonMain/AgentActivity.kt) отдельно передаёт промежуточные действия с пределом 180 dp. На время выделения промежуточный текст фиксируется. Сворачивание журнала оставляет основную реплику доступной.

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
| `maxHeight` | Верхняя граница области журнала без заголовка | `Dp` | Нет | `208.dp` |
| `reserveHeight` | Резерв всей указанной высоты при слежении за журналом | `Boolean` | Нет | `true` |
| `duration` | Длительность работы для итоговой подписи журнала | `Duration` | Нет | `Duration.ZERO` |
| `collapseOnComplete` | Автоматическое закрытие при внутреннем управлении и обычном движении | `Boolean` | Нет | `true` |
| `expanded` | Внешнее состояние готового журнала. При `null` выбор локальный | `Boolean?` | Нет | `null` |
| `onExpandedChange` | Запрос нового состояния журнала или уведомление о локальном выборе | `((Boolean) -> Unit)?` | Нет | `null` |
| `activeLabel` | Собственная подпись во время работы | `String?` | Нет | `null` |
| `summary` | Собственная итоговая подпись вместо рассчитанной по времени | `String?` | Нет | `null` |
| `onLink` | Получатель адреса при выборе ссылки во встроенном Markdown | `((String) -> Unit)?` | Нет | `null` |
| `content` | Собственный способ отрисовки текущей строки или документа | `(@Composable (String) -> Unit)?` | Нет | `null` |
