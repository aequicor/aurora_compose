# Редактор запроса

`AuroraPromptComposer` подходит для отправки задания из карточки документа или панели инструментов. Черновик содержит исходный Markdown, выделение, ссылки на сообщения и файлы. Когда нужна также история переписки и настройка модели, используйте [полный чат](../../../../composer/agent-chat/docs/Specification.md). Оба вызова выводят одну и ту же [панель Composer](../commonMain/AuroraPromptComposer.kt).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun LocalPromptExample() {
    val state = remember { AgentChatState("notes") }
    AuroraPromptComposer(state, { event ->
        if (event is ChatAction.Send) {
            val turn = event.turn
            state.delivery(turn.attempt)
            state.receive(turn.attempt, 1, AgentMessage(turn.replyId))
        }
    })
}
```

Введите `**Итоги**` и нажмите Enter. Пример имитирует немедленный ответ. Черновик очищается и поле готово к следующему запросу. Данные остаются внутри `state`. Для сети обработайте событие один раз на стороне приложения и обновляйте состояние в потоке UI. Один экземпляр [AgentChatState](../../../../composer/agent-chat/commonMain/AgentChatState.kt) соответствует одному диалогу. При смене экземпляра локальные меню, IME и операции импорта завершают свой жизненный цикл.

## Состав

- [Цитата](../../chat_reference/docs/Specification.md) показывает, на какое сообщение отвечает пользователь. Её можно убрать, сохранив текст черновика.
- [Карточка вложения](../../chat_attachment/docs/Specification.md) показывает файл в черновике и позволяет удалить его до отправки.
- [Список подсказок](../../chat_suggestions/docs/Specification.md) открывается у каретки и позволяет выбрать один из найденных вариантов.

## PRM-01. Отправка и остановка

Следующий пример оставляет запрос активным до остановки. Напечатайте второй текст во время ответа, нажмите квадрат и проверьте, что черновик сохранился.

```kotlin
@Composable
fun StoppablePromptExample() {
    val state = remember { AgentChatState(ChatSnapshot("job", draft = ChatDraft("Проверь план"))) }
    AuroraPromptComposer(state, { action ->
        when (action) {
            is ChatAction.Send -> state.delivery(action.turn.attempt)
            is ChatAction.Stop -> {
                val reply = requireNotNull(state.snapshot.turn).replyId
                state.receive(action.attempt, 1, AgentMessage(reply, status = ReplyStatus.Stopped))
            }
            else -> Unit
        }
    })
}
```

1. [ChatDraft.canSend](../../../../composer/agent-chat/commonMain/ChatDraft.kt) исключает пустой текст и пробелы без других данных. Цитата или файл достаточны при соответствующих `quoteOnly` и `attachmentOnly`. Запрещённое вложение, ошибка, незаконченная передача или недопустимая цитата блокируют весь запрос.
2. [ChatSnapshot.canSend](../../../../composer/agent-chat/commonMain/ChatModel.kt) также учитывает соединение, очередь вопросов, текущую попытку и подтверждение настроек. [ChatUi.send](../../../../composer/agent-chat/commonMain/ChatUi.kt) ждёт окончания импорта и проверки файлов. При отказе черновик остаётся на месте.
3. [AgentChatState.send](../../../../composer/agent-chat/commonMain/AgentChatState.kt#L69) фиксирует пользовательское сообщение и попытку, очищает черновик и его историю до `onAction`. Изменение не переигрывается при повторной композиции. Ошибка `delivery` завершает попытку. Ответ `receive` принимает только новый номер ревизии для совпадающих попытки и идентификатора ответа.
4. Пока идёт ответ, кнопка запрашивает `Stop`. Enter повторно не отправляет и не останавливает. Во время остановки, при отключении или `stop = false` кнопка заблокирована. `stopFailed` показывает причину и снова разрешает остановку. Без ленты переход к источнику с идентификатором передаёт `OpenSource` владельцу.

Проверка Desktop [sendAndStopAreSingleActionsWithoutAFeed](../desktopTest/PromptComposerTest.kt) сравнивает последовательность действий, исходную разметку, перенос строки и второй черновик.

## PRM-02. Живая разметка и клавиатура

Выделите слово мышью, касанием или с помощью Shift и стрелок. [Кнопка «Т»](../../../../composer/agent-chat/commonMain/Composer.kt) появляется у выделенного фрагмента в активном поле. При нехватке места сверху она перемещается под строку. В многострочном выделении ориентиром служит строка, где заканчивается выделение. Кнопка скрывается при снятии выделения. Если выделение включает карточку цитаты, меню форматирования не показывается.

Нажмите «Т» или Shift+F10. Выберите полужирное начертание, курсив, код, список, изменение отступа, отмену или повтор. Esc закрывает меню без изменения черновика. В [PromptComposerTest](../desktopTest/PromptComposerTest.kt) сценарий `formattingFollowsSelectionWithoutChangingTheDraftOnDismiss` проверяет выбор команды и закрытие меню с клавиатуры.

Вставьте в первый пример несколько строк списка или ограждённый блок кода. [ChatEditor и DocumentLayout](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) сохраняют исходные позиции выделения и резервируют высоту под отрисованный блок. Разметка открывается в месте редактирования. При вводе через IME комбинации редактора пропускаются до завершения композиции текста. Промежуточные правки одной композиции образуют один шаг отмены. Внешняя замена текста или выделения сбрасывает прежний диапазон IME. Поведение IME описано по исходному коду.

| Действие | Результат |
| --- | --- |
| Enter или Enter цифрового блока | Сначала выбор подсказки, иначе отправка. Удержание до отпускания не создаёт вторую попытку. Meta+Enter без остальных модификаторов не отправляет. |
| Shift, Ctrl или Alt с Enter | [newLine](../../../../composer/agent-chat/commonMain/editor/MarkdownDocument.kt) продолжает список, сбрасывает отметку задачи или завершает пустой пункт. При выделении заменяет его переводом строки. |
| Ctrl/Meta+Z, с Shift или Ctrl/Meta+Y | Отмена или повтор правки текста и цитат. Состав вложений сохраняется. |
| Esc и F2 | Esc закрывает подсказки, затем при следующем нажатии активный блок, затем режим правки или ответа. F2 снова открывает исходник блока под кареткой. |
| Стрелки влево и вправо, Backspace и Delete у цитаты | Без выделения и Ctrl, Meta, Shift переходят через один маркер или удаляют одну цитату. Остальной ввод обрабатывает поле Aurora. |

### Подсказки

```kotlin
@Composable
fun PeoplePromptExample() {
    val state = remember { AgentChatState("team") }
    val people = remember {
        CompletionSource(setOf('@')) { query ->
            listOf("Анна", "Ася").filter { it.startsWith(query.term, true) }.map {
                CompletionItem(it, it, "Команда", CompletionAction.Insert(it))
            }
        }
    }
    AuroraPromptComposer(state, { event ->
        if (event is ChatAction.Send) state.receive(event.turn.attempt, 1, AgentMessage(event.turn.replyId))
    }, services = ChatServices(completions = listOf(people)))
}
```

Введите `@а`, нажмите ↓ и Enter. Появится второе имя с пробелом в конце строки. Фокус остаётся в редакторе. В [findCompletion](../../../../composer/agent-chat/commonMain/Completions.kt) запуск требует свёрнутого выделения и начала токена после разделителя. Внутри кода, адреса ссылки или слова поиск подавляется. Срабатывает первый подходящий провайдер. `Insert` заменяет токен, `Link` создаёт Markdown-ссылку, `Attach` добавляет файл, `Custom` передаёт `Completion` после замены.

[CompletionPopup и Suggestions.handle](../../../../composer/agent-chat/commonMain/editor/Suggestions.kt) показывают загрузку, пустую выдачу или повтор после ошибки. Через 95 мс запускается поиск, дубликаты внутри категории исключаются. Поздний ответ не заменяет изменённый токен. Стрелки обходят список циклически. Во время загрузки Enter не отправляет. Щелчок вне списка или Esc закрывает его. [ChatPopupPosition](../../../../composer/agent-chat/commonMain/ChatControls.kt) предпочитает место над кареткой и ограничивает панель окном. Desktop-тест [keyboardCompletionPrecedesSending](../desktopTest/PromptComposerTest.kt) проверяет выбор, отсутствие отправки и обход фокуса.

Если в примере заменить текст перед упоминанием, сохранив длину префикса, Esc должен закрыть текущую выдачу. При `ChatCapabilities(attachments = false)` редактор пропускает варианты `Attach`. Вставка в середине слова заменяет весь токен вплоть до следующего разделителя. Desktop-тест [escapeAfterEquivalentQueryAndDisabledAttachmentKeepTheDraft](../desktopTest/PromptComposerTest.kt) проверяет текст и позицию каретки после этих действий. [switchingChatCancelsThePendingQueryAndReleasesEnter](../desktopTest/PromptComposerTest.kt) проверяет отмену поиска при допечатывании и смене диалога, затем отправку в новом чате.

## PRM-03. Ограниченная ширина и вложения

```kotlin
@Composable
fun FilePromptExample() {
    val state = remember { AgentChatState("review") }
    val access = ChatFileAccess(pick = {
        listOf(ChatFile("doc", "report.md", "text/markdown", "# Итоги".encodeToByteArray()))
    })
    AuroraPromptComposer(state, { event ->
        if (event is ChatAction.Send) state.receive(event.turn.attempt, 1, AgentMessage(event.turn.replyId))
    }, Modifier.width(320.dp), ChatServices(files = access))
}
```

Нажмите «+» и введите `a/b.md`. Подтверждение заблокировано. Исправьте имя, подтвердите, откройте файл в поле и удалите [карточку вложения](../../chat_attachment/docs/Specification.md). Отмена не добавляет файл. [reviewBeforeAttachingAndRemoveFromDraft](../desktopTest/PromptComposerTest.kt) проверяет этот путь с локальным файлом на Desktop.

Для системного выбора замените объявление `access` на `val access = rememberChatFileAccess()`. [AttachmentControl и AttachmentDialogs](../../../../composer/agent-chat/commonMain/files/Attachments.kt) показывают одну операцию сразу, две через меню. При отсутствии `pick` и `paste` «+» скрыт. Подключённый `dropTarget` принимает файлы над редактором, Ctrl/Meta+V вызывает `paste` только при отсутствии текста в буфере. Запрет вложений отключает эти пути. Для нескольких файлов проверка идёт по очереди. У изображения доступна правка при разрешении, а для связанного документа можно отложить чтение. После последнего диалога запрашивается фокус редактора.

[Composer](../commonMain/AuroraPromptComposer.kt) занимает доступную ширину. Напечатайте длинное слово или нажмите Shift+Enter несколько раз. Автоматический перенос сохраняет исходный текст, а Shift+Enter добавляет перевод строки. При привязке снизу растёт верхний край поля. После достижения половины высоты контейнера плюс 50 dp прокручивается текст. В неограниченном по высоте родителе пределы составляют 310 dp для текста и 360 dp для панели. Список файлов прокручивается после 126 dp. Родитель может ограничить всю капсулу сильнее. [AuroraAgentChat](../../../../composer/agent-chat/commonMain/AgentChat.kt) задаёт предел ширины 760 dp и резервирует место для вопросов.

## PRM-04. Фокус и движение

Повторите ввод при смене светлой и тёмной темы. Tab и Shift+Tab перемещают фокус без вставки табуляции. В поле видна каретка, обводка не усиливается. Статус объявляется через `LiveRegionMode.Polite`. При появлении экранной клавиатуры сфокусированный редактор запрашивает прокрутку в видимую область. Фактическое размещение зависит от хоста.

[promptResize](../../../../motion/motion/commonMain/chat/PromptMotion.kt) перенаправляет пружину от текущего размера при новой правке. Для проверки установите в родительской теме `motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)` с импортами `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Высота панели меняется сразу. [ChatIcon](../../../../composer/agent-chat/commonMain/ChatControls.kt) применяет общий профиль нажатия. Описание IME, перетаскивания и платформенных служб основано на обработчиках, Desktop-тесты выше используют программный ввод и локальные данные.

## PRM-05. Стеклянное поле без рамки

Образец для размеров и типографики — Heartbeat-v2, экран AI Studio. В [PromptHbTest](../desktopTest/PromptHbTest.kt) проверяются оба состояния после прокрутки истории. В Aurora [promptGlass](../commonMain/AuroraPromptComposer.kt) объединяет полупрозрачную заливку темы и внешнюю тень. По всей высоте капсулы действует одна заливка. [noBrightLineAtTopOfGlass](../desktopTest/PromptViewportTest.kt) сравнивает первые две строки пикселей с фоном внутри поля. На Desktop и в веб-версии [фильтр Skia](../jvmMain/PromptBlur.desktop.kt) размывает подложку с σ 12 dp в пределах капсулы. Текст, кнопки и каретка рисуются поверх. Альфа заливки составляет 72 % в обеих темах. На Android 12 и новее лента размывается под полем, а [rememberPromptWallpaper](../androidMain/PromptBlur.android.kt) размывает обои в превью. На более ранних версиях и при отдельном вызове вне этих контейнеров на Android остаётся тонировка. Контрастный фон в [glassBlursTheBackdropAndKeepsItsTint](../desktopTest/PromptViewportTest.kt) позволяет отличить размытие от непрозрачной заливки.

Один стеклянный островок объединяет «+», текст и отправку или остановку. Кнопки выровнены по нижней границе области ввода внутри островка. В стандартной теме минимальная высота 50 dp, диаметр кнопок 32 dp. На сенсорном экране размеры составляют 56 и 48 dp. На Desktop радиус капсулы 16 dp, между кнопками и текстом 8 dp. От кнопок до края 9 dp, по вертикали у текста 14 dp. Шрифт Body 15/22 sp. Четыре строки занимают 116 dp. На сенсорном экране отступы кнопок и текста составляют 4 и 16 dp соответственно. При прокрутке [лента](../../../../composer/agent-chat/commonMain/ChatViewport.kt) заходит под панель. Размытие 6 dp нарастает за 32 dp, в последних 48 dp поверх фона появляется зелёная дымка в цвет панели. Превью резервирует 240 dp для панели и фона.

[Пример движения](../desktopTest/AiChatPromptRecordingTest.kt) вводит новую строку через Shift+Enter, дописывает текст и удаляет строку. [promptTextResize](../../../../motion/motion/commonMain/chat/PromptMotion.kt) меняет высоту внутри постоянных отступов. Первая строка остаётся у верхнего отступа, следующая появляется после того, как помещается целиком. При прерывании движение продолжается от текущей высоты. После достижения предела текст можно прокручивать по пикселям.

| Состояние в [превью](Page.kt) | Что проверить |
| --- | --- |
| Пусто, заполнено, без вложений | Введите текст. Стрелка становится активной. При запрете вложений исчезают «+» и файлы. При изменении разрешений владелец сохраняет черновик, отправка с запрещённым файлом заблокирована. |
| Несколько строк, прокрутка, Markdown | Перенесите строку, затем удалите её. Капсула меняет высоту, кнопки остаются внизу. |
| Вложения, загрузка, ошибка файла | Откройте файл. Команды изменения, удаления и доступного повтора находятся в диалоге. Ошибка или незавершённая загрузка блокирует отправку. |
| Цитата, ответ, правка | Нажмите карточку, чтобы перейти к источнику или убрать связь. Esc снимает ответ или режим правки. |
| Отправка, работа, ожидание при активном запросе | Введите следующий запрос. В поле остаётся квадрат остановки. Подпись активности доступна экранному диктору на кнопке и не занимает строку. |
| Остановка, ошибка остановки, нет связи | Повторная остановка заблокирована до отказа или завершения. При отказе видна причина и доступна ещё одна попытка. При отсутствии связи основное действие заблокировано. |

## PRM-06. Цитаты и живой Markdown

```kotlin
@Composable
fun QuotedPromptExample() {
    val state = remember {
        AgentChatState("review").also {
            it.addQuote(MessageReference("report", "Сборка готова", "Alex"))
            val draft = it.draft
            it.editDraft(draft.replace(draft.selection, "\nПроверь **тесты**.\nСверь `README`."))
        }
    }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) {
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId))
        }
    })
}
```

В [QuotedPromptExample](../desktopTest/PromptComposerArticleExamples.kt) переместите каретку внутрь слова «тесты» и обратно. В режиме smart-live-render-preview [MarkdownProjection](../../../../../src/commonMain/kotlin/ru/aequicor/uikit/primitives/markdown/MarkdownProjection.kt) раскрывает разметку редактируемого фрагмента. Остальной текст остаётся оформленным. Нажмите блок кода или ячейку таблицы для правки. Esc возвращает предпросмотр. Отправляется исходный текст вместе со структурированными ссылками.

[AgentChatState.addQuote](../../../../composer/agent-chat/commonMain/AgentChatState.kt) вставляет ссылку в выделение при разрешённых цитатах. [ChatDraft.quote](../../../../composer/agent-chat/commonMain/ChatDraft.kt) создаёт новую версию черновика. Каждая цитата занимает один маркер. Для ответа на сообщение целиком передайте ссылку в `replyTo`. Клик по [карточке](../../../../composer/agent-chat/commonMain/editor/ChatBlocks.kt) открывает источник. Правый клик, долгое касание или Shift+F10 на карточке открывают диалог для удаления и раскрытия длинной цитаты. При отсутствии идентификатора источника достаточно обычного клика. [InlineQuoteEditingTest](../../../../composer/agent-chat/desktopTest/InlineQuoteEditingTest.kt) проверяет каретку с обеих сторон, выделение, переход, раскрытие и удаление на Desktop.

## PRM-07. Полоса прокрутки

Выберите «Прокрутка» в [превью](Page.kt). [PromptScrollbar](../commonMain/PromptScrollbar.kt) показывает справа бегунок шириной 4 dp, когда текст длиннее видимой области. Высота бегунка пропорциональна доле видимого текста, минимальная высота 22 dp при достаточном месте. Прокрутите текст колёсиком или потяните бегунок. После сокращения текста он исчезает. Место справа зарезервировано постоянно, поэтому появление бегунка не меняет переносы строк.

[EditorViewportNode](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) передаёт внешнему контейнеру текущий размер поля. В открытом превью нажмите Shift+Enter несколько раз. Низ поля остаётся на месте, каретка прокручивается внутри документа. На Desktop [composerKeepsPageStillOnNewLine и thumbTracksOverflowAndDisappearsForShortText](../desktopTest/PromptViewportTest.kt) проверяют положение страницы при ширине 320 и 1280 dp, перетаскивание и удаление текста.

## Публичный API

[AuroraPromptComposer(state, onAction, modifier, services)](../commonMain/AuroraPromptComposer.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `state` | Диалог, попытка, черновик, выбор и история правок | `AgentChatState` | Да | — |
| `onAction` | Получает однократные действия, в том числе отправку, остановку, повтор файла и открытие источника | `(ChatAction) -> Unit` | Да | — |
| `modifier` | Ограничения и внешнее оформление панели | `Modifier` | Нет | `Modifier` |
| `services` | Провайдеры подсказок, файлов, диаграмм, HTML и времени | `ChatServices` | Нет | `ChatServices()` |
