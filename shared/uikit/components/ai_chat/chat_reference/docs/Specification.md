# Цитата в чате

В примере «Черновик» цитата встроена в [редактор запроса](../../prompt_composer/docs/Specification.md). Она находится между двумя обычными строками. Текст и цитата используют один фокус ввода, один диапазон выделения и одну историю отмены. В режимах «Свёрнуто» и «Развёрнуто» можно проверить представление той же ссылки в сообщении. Переход по ссылке в [чате](../../../../composer/agent-chat/docs/Specification.md) ведёт к конкретной реплике, этапу или результату инструмента.

Переключатели `textBefore` и `textAfter` в свойствах примера включают абзацы до и после цитаты. Снимите обе отметки, чтобы проверить черновик из одной цитаты. Если вы уже заменили текст вручную, сначала сбросьте пример. В режиме сообщения на этих же местах находятся настройки выделения и удаления.

## Ввод между абзацами

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton

@Composable
fun QuoteInPromptExample() {
    val state = remember {
        val origin = AgentMessage("check", "Тесты пройдены", "14:07")
        val quote = MessageReference(origin.id, origin.text, "Агент")
        val draft = ChatDraft(
            "Проверка релиза\n$QuoteMarker\nОсталось проверить **Android**.",
            quotes = listOf(quote),
        )
        AgentChatState(ChatSnapshot("release", listOf(origin), draft))
    }
    var showingSource by remember { mutableStateOf(false) }
    if (showingSource) {
        Column {
            AuroraChatMessage(state.snapshot.messages.first())
            AuroraButton("Назад", { showingSource = false })
        }
    } else {
        AuroraPromptComposer(state, { action ->
            when (action) {
                is ChatAction.OpenSource -> showingSource = true
                is ChatAction.Send -> state.receive(
                    action.turn.attempt, 1, AgentMessage(action.turn.replyId, "Принято"),
                )
                else -> Unit
            }
        })
    }
}
```

**REF-03. Каретка.** Вызовите `QuoteInPromptExample()` в `AuroraTheme`. Нажмите у левого или правого края строки «Тесты пройдены». На этом краю появляется одна каретка высотой с обычную строку текста. Ввод с выбранной стороны сохраняет фрагмент и ссылку. Нажмите в центре цитаты и вернитесь кнопкой «Назад». Введённый текст остаётся на месте.

[ChatDraft](../../../../composer/agent-chat/commonMain/ChatDraft.kt) связывает каждый символ `QuoteMarker` с одним элементом `quotes` в порядке появления. Для вставки в существующий текст вызовите `state.addQuote(reference)`. Если выделен диапазон, он будет заменён. Не записывайте маркер в свойство текста отдельно от ссылки. Обычные переводы строк сохраняются. [InlineChatReference](../commonMain/InlineChatReference.kt) занимает один абзац поля, даже если сам фрагмент занимает несколько строк.

| Действие | Результат |
|---|---|
| ← и → | Каретка проходит край цитаты, противоположный край и продолжается в соседней строке. |
| ↑ и ↓ | Переход через многострочную цитату проходит без остановки на каждой строке превью. |
| Home и End на цитате | Переход к левому или правому краю того же объекта. |
| Shift со стрелками | Начало выделения остаётся на месте. Изменить направление можно без нового клика. |
| Ctrl+A или ⌘A | Выделяется весь черновик. Метки Markdown остаются скрытыми, геометрия текста сохраняется. |
| Backspace справа, Delete слева | Цитата удаляется целиком. Пустая строка, которую добавил автор, остаётся. |
| Вырезание и отмена | В текстовом буфере строки цитаты получают префикс `>`. Отмена возвращает ссылку и исходное направление выделения. |

**REF-04. Выделение.** Выделите мышью часть первой строки, цитату и начало последней строки. Повторите в обратном направлении. Протягивание через карточку не открывает источник. Выделите всё и сужайте диапазон с конца. У текста, встроенного кода и цитаты общая заливка. Пока конец выделения движется, заголовок цитаты и соседние строки не перестраиваются.

[QuoteEditing](../../../../composer/agent-chat/commonMain/editor/QuoteEditing.kt) получает координаты из реальной раскладки. [SelectionStops](../../../../composer/agent-chat/commonMain/editor/SelectionStops.kt) пропускает скрытые разделители Markdown. [DraftClipboard](../../../../composer/agent-chat/commonMain/editor/QuoteClipboard.kt) исключает служебный маркер из внешнего текста. Вставка такого текста в другой документ переносит Markdown. Для восстановления ссылки на точное место используйте отмену.

Левый край цитаты совпадает с началом строки текста. В стандартной теме Desktop нажмите в пределах первых 4 dp самой цитаты, чтобы поставить каретку перед ней. Справа остаётся отступ 20 dp. Каретка шириной 1 dp мигает с интервалом 500 мс. При сокращённом движении она остаётся видимой. В раскрытой цитате переход на соседнюю строку учитывает всю высоту фрагмента. Две цитаты подряд разделяет один малый отступ. Изменение высоты не создаёт лишнего абзаца.

**REF-05. Обратный проход.** Выделите фразу «Осталось проверить Android.» от конца к началу. Удерживайте Option+Shift на Mac или Ctrl+Shift на Windows. Нажмите ←, затем →. Первая команда добавляет цитату, вторая возвращает ровно прежнюю фразу. Справа от цитаты не должно быть отдельной полосы. Повторите от первого абзаца с → и ←. При двух соседних ссылках каждая входит и выходит из диапазона отдельно. После возврата скопируйте текст через ⌘C или Ctrl+C. В начале копии нет перевода строки, выделение не сбрасывается. Ещё один шаг в сторону цитаты добавляет её к выделению. Если скопировать весь диапазон, цитата передаётся в Markdown без служебного символа. Вырежьте только цитату и отмените операцию. Ссылка и направление выделения восстанавливаются.

[Сравнение диапазонов и пикселей](../../../../composer/agent-chat/desktopTest/QuoteWordSymmetryTest.kt) проверяет обе стороны в двух темах и масштабах. Авторские пробелы остаются в черновике. Отдельный режим Shift без Option или Ctrl по-прежнему допускает посимвольное выделение перевода строки.

### Как выделить фрагмент через цитату

В примере выше протяните от `р¦елиза` до `Оста¦лось`. Повторите снизу вверх. В обоих направлениях в выделение входят `елиза`, одна ссылка и `Оста` с двумя переносами. При двойном щелчке удерживайте второе нажатие левой кнопки. Тогда выделяются «релиза» и «Осталось» целиком. Если сместить указатель назад, в начальном слове останется выделено только оно. Shift + клик переносит подвижную границу от сохранённой точки. При нажатии на значок справа с Shift меняется только диапазон.

[Все исходные состояния, действия и результаты P01–P40](../../prompt_composer/docs/Specification.md) включают быстрые движения, движение через обе половины ссылки, смену направления, два источника, границы Markdown и продолжение клавиатурой. [`QuotePointerSelectionTest`](../../../../composer/agent-chat/desktopTest/QuotePointerSelectionTest.kt) проверяет направление и совпадение подсветки при обратном проходе. Для [панели ответа](../../chat_reply/docs/Specification.md) действуют другие правила. Она находится выше текста, не входит в выделение и не добавляет маркеров в буфер.

**REF-06. Две цитаты.** Сбросьте пример и выберите «Две цитаты». Первая карточка содержит «Тесты», вторая — «Сборка». У каждой свой источник. Для P33–P38 протяните выделение от `р¦елиза` до `Оста¦лось` в обоих направлениях. Повторите по словам, удерживая второе нажатие, и от каретки с Shift. В буфере обе цитаты идут в порядке чтения. Пары `\r\n` остаются целыми, маркеры объектов в копию не попадают. По очереди откройте каждую карточку и вернитесь в редактор. Удалите первую. Вторая остаётся в тексте и по-прежнему ведёт к своей реплике.

## Цитата в сообщении

```kotlin
@Composable
fun ReplyQuote() {
    AuroraChatReference(MessageReference("answer", "Все тесты прошли.", "Агент"))
}
```

Поместите пример в `AuroraTheme`. Короткая карточка показывает автора, текст, цветную полосу и знак цитаты. Пока приложение не передало обработчики, текст остаётся статическим, кнопки удаления нет.

## Длинный фрагмент

**REF-01.** Запустите `LongQuoteExample`.

```kotlin
@Composable
fun LongQuoteExample() {
    val quote = MessageReference("build", "Сборка\nAndroid\nDesktop\nWeb", format = OutputKind.Text)
    AuroraChatReference(quote)
}
```

На четвёртой исходной строке появляется кнопка раскрытия. В свёрнутом виде видны первые три строки и многоточие. Нажмите кнопку дважды. Сначала появится Web, затем фрагмент вернётся к исходному размеру. Для однострочного текста порог равен 128 единицам UTF-16. На 129-й действует то же правило. Если граница проходит внутри суррогатной пары, весь символ остаётся за многоточием. При переходе к источнику обработчик получает его полностью. Перенос из-за узкого окна не считается новой исходной строкой. Для короткого текста переключателя нет. [AuroraChatReference](../commonMain/AuroraChatReference.kt) хранит локальное состояние по значению `reference`. Другая ссылка начинает со свёрнутого состояния.

Чтобы управлять состоянием из приложения, используйте `ControlledQuoteExample`.

```kotlin
@Composable
fun ControlledQuoteExample() {
    val quote = MessageReference("build", "Сборка\nAndroid\nDesktop\nWeb", format = OutputKind.Text)
    var open by remember { mutableStateOf(true) }
    AuroraChatReference(quote, expanded = open, onExpandedChange = { open = it })
}
```

Карточка сразу развёрнута. Нажатие запрашивает новое значение. Содержимое изменится, когда родитель его передаст. Если оставить только `expanded = true`, полный текст останется без переключателя. При `expanded = false` без обработчика закреплён короткий вид. При `expanded = null` карточка сама обновит состояние и сообщит новое значение через `onExpandedChange`, если обработчик задан.

## Переход к источнику

**REF-02.** Запустите `FollowQuoteExample`.

```kotlin
@Composable
fun FollowQuoteExample() {
    val reply = AgentMessage("answer", "Все тесты прошли.", "14:07")
    var viewing by remember { mutableStateOf(false) }
    Column {
        if (viewing) {
            AuroraChatMessage(reply)
            AuroraButton("Назад", { viewing = false })
        } else {
            AuroraChatReference(
                MessageReference(reply.id, reply.text, "Агент"),
                onFollow = { viewing = it.sourceId == reply.id },
            )
        }
    }
}
```

Нажмите текст. Пример сопоставит идентификатор и покажет [сообщение](../../chat_message/docs/Specification.md) со временем. «Назад» вернёт карточку. Обработчик получает полную [MessageReference](../../../../composer/agent-chat/commonMain/ChatDraft.kt), даже если часть текста скрыта. Кнопки раскрытия и удаления обрабатывают нажатия независимо.

В виджете [ReferenceCard](../../../../composer/agent-chat/commonMain/editor/ChatBlocks.kt) передаёт ссылку в [ChatUi.jump](../../../../composer/agent-chat/commonMain/ChatUi.kt). При отсутствии `sourceId` появляется сообщение о недоступности источника. Если переписка не отображается, приложение получает `ChatAction.OpenSource`. Если переписка открыта, но указанного сообщения в ней нет, виджет также сообщает об этом пользователю.

Для доступной реплики виджет раскрывает нужный этап работы, сохраняя черновик. [ReferenceNavigation.Follow](../../../../composer/agent-chat/commonMain/messages/ReferenceNavigation.kt) прокручивает список к указанному диапазону. Если конкретный фрагмент исчез, виджет выделяет реплику и сообщает о недоступности фрагмента. Прокрутка вручную отменяет незавершённый переход.

## Выделение и удаление

Запустите `RemoveQuoteExample`.

```kotlin
@Composable
fun RemoveQuoteExample() {
    var present by remember { mutableStateOf(true) }
    if (present) {
        AuroraChatReference(
            MessageReference(null, "Запусти тесты", "Вы"),
            outgoing = true,
            selected = true,
            onRemove = { present = false },
        )
    } else AuroraButton("Восстановить", { present = true })
}
```

Фон и полоса используют цвета сообщения пользователя. `selected` добавляет заливку выделенного текста и передаёт состояние средствам доступности. Клик по карточке не меняет флаг. Нажмите крестик. Обработчик примера скроет карточку. Для восстановления используйте появившуюся кнопку. При отсутствии `onRemove` крестик скрыт. Если между нажатием и отпусканием подставить другую цитату, действие отменится. Это проверяет [aReplacementQuoteDoesNotInheritAPendingRemoval](../desktopTest/ChatReferenceComponentTest.kt) на Desktop.

В самом чате [DocumentLayout](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) вычисляет выделение по пересечению с маркером цитаты. Чтобы удалить цитату в редакторе, нажмите на неё правой кнопкой мыши или удерживайте касание и выберите удаление в диалоге. Обработчик сверяет актуальность черновика, заменяет диапазон маркера пустой строкой и запрашивает фокус ввода. Если содержимое успело измениться, устаревшее действие не применяется. В отправленном сообщении кнопки удаления нет.

## Формат и размеры

[MessageReference](../../../../composer/agent-chat/commonMain/ChatDraft.kt) хранит идентификатор источника, текст, необязательное имя, адрес фрагмента и формат. В первом примере измените текст и передайте `format` по таблице.

| Значение [OutputKind](../../../../composer/agent-chat/commonMain/ChatModel.kt) | Текст | Результат |
|---|---|---|
| `Markdown` по умолчанию | `**Итог**` | Выделенное слово |
| `Text` | `**Итог**` | Видны звёздочки |
| `Code` | `val tests = 12` | Шрифт кода и подсветка ключевого слова |
| `Diff` | `+ Web` | Подсветка добавленной строки |

За код и изменения отвечает [codePreview](../../chat_code/commonMain/ChatCode.kt). В режиме `Diff` строки с минусом показывают удаление, с `@` — заголовок фрагмента. Автор без имени (`author = null`) не занимает строку.

[Карточка](../commonMain/AuroraChatReference.kt) занимает доступную ширину. Полоса слева занимает 2 dp, кнопки 26 dp на компьютере и 48 dp при сенсорном вводе. Текст получает оставшееся место с отступами 8 dp по горизонтали и 4 dp по вертикали. Высота следует за содержимым. Цвета зависят от темы и стороны источника. Обычный текст использует `bodySmall`, автор — `caption`, код и изменения — `code`.

## Клавиатура и Motion

Tab и Shift+Tab обходят только доступные действия. При наличии `onFollow` текст и автор составляют одну кнопку. Дальше доступны раскрытие и удаление, если они показаны. Enter и пробел активируют текущую цель. Кнопки имеют локализованные имена. Фокус и наведение меняют заливку, не добавляя рамку. Самостоятельная карточка не запрашивает фокус после удаления или перехода.

[smoothContentSize](../../../../motion/motion/commonMain/resize/ContentResize.kt) меняет высоту с пружиной `Aurora.motion.gentleSpring`. Нажмите раскрытие ещё раз до завершения движения. Цель изменится с текущей высоты. В списке чата [DisclosureTarget.hold](../../../../motion/motion/commonMain/chat/DisclosureAnchor.kt) удерживает положение кнопки при изменении высоты. Вне списка компенсация прокрутки не нужна. Нулевой `motion.normal` сам по себе не отключает пружину изменения размера.

## Проверки

- [InlineQuoteEditingTest](../../../../composer/agent-chat/desktopTest/InlineQuoteEditingTest.kt) проверяет границы, высокие и соседние цитаты, вырезание, замену и отмену.
- [QuoteSelectionPaintTest](../../../../composer/agent-chat/desktopTest/QuoteSelectionPaintTest.kt) сравнивает каждый видимый шаг с обратным проходом в обеих темах.
- [QuoteDragRegressionTest](../../../../composer/agent-chat/desktopTest/QuoteDragRegressionTest.kt) сравнивает движение мыши разной скорости, Ctrl+A и изменение направления выделения.
- [Покадровая проверка](../../../../composer/agent-chat/visualTest/inline_quote.py) сравнивает позиции с нативным редактором AI Studio.

- На Desktop [collapsedQuoteKeepsSurrogatePairsAndTheFullSource](../desktopTest/ChatReferenceComponentTest.kt) проверяет свёрнутый текст на границе эмодзи и передачу полного фрагмента при переходе.
- [ChatReferenceComponentTest.automaticDisclosureResetsWhenTheReferenceChanges](../desktopTest/ChatReferenceComponentTest.kt) на Desktop проверяет обе границы длины, сброс раскрытия и отсутствие недоступных действий.
- [controlsDispatchIndependentlyAndFollowKeepsTheFullTarget](../desktopTest/ChatReferenceComponentTest.kt) проверяет синтетическое касание, изменение высоты, выделение, исходный адрес и независимое удаление на ширине 320 dp.
- [MessageActionsTest.jumpReopensOnlyTheRequestedOutputAndRetainsDraft](../../../../composer/agent-chat/desktopTest/MessageActionsTest.kt) проверяет переход в нужный вывод без изменения черновика. [AgentChatFlowsTest.formattedDraftWithQuotesHasRealGeometryAndAtomicUndo](../../../../composer/agent-chat/desktopTest/AgentChatFlowsTest.kt) проверяет удаление маркера и отмену. [MessageHoverTest.hoverColorsRespectTheSourceOfEachQuoteWithoutChangingItsHeight](../../../../composer/agent-chat/desktopTest/MessageHoverTest.kt) сравнивает заливки и границы в темах и палитрах виджета.

## Параметры

[Объявление AuroraChatReference](../commonMain/AuroraChatReference.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `reference` | `MessageReference` | Да | — | Исходный фрагмент с адресом |
| `modifier` | `Modifier` | Нет | `Modifier` | Внешняя строка карточки |
| `outgoing` | `Boolean` | Нет | `false` | Использовать цвета исходящей реплики |
| `selected` | `Boolean` | Нет | `false` | Показать выделение |
| `expanded` | `Boolean?` | Нет | `null` | Полный или сокращённый вид, при null состояние локальное |
| `onExpandedChange` | `((Boolean) -> Unit)?` | Нет | `null` | Запрос раскрытия или сворачивания |
| `onFollow` | `((MessageReference) -> Unit)?` | Нет | `null` | Действие по нажатию на текст |
| `onRemove` | `(() -> Unit)?` | Нет | `null` | Запрос удаления |
