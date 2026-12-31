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

Откройте скрепку и введите `a/b.md`. Подтверждение заблокировано. Исправьте имя, подтвердите и удалите [карточку вложения](../../chat_attachment/docs/Specification.md). Отмена не добавляет файл. [reviewBeforeAttachingAndRemoveFromDraft](../desktopTest/PromptComposerTest.kt) проверяет этот путь с локальным файлом на Desktop.

Для системного выбора замените объявление `access` на `val access = rememberChatFileAccess()`. [AttachmentControl и AttachmentDialogs](../../../../composer/agent-chat/commonMain/files/Attachments.kt) показывают одну операцию сразу, две через меню. При отсутствии `pick` и `paste` скрепка скрыта. Подключённый `dropTarget` принимает файлы над редактором, Ctrl/Meta+V вызывает `paste` только при отсутствии текста в буфере. Запрет вложений отключает эти пути. Для нескольких файлов проверка идёт по очереди. У изображения доступна правка при разрешении, а для связанного документа можно отложить чтение. После последнего диалога запрашивается фокус редактора.

[Composer](../commonMain/AuroraPromptComposer.kt) заполняет ширину родителя. При ширине или высоте менее 380 dp стандартный промежуток уменьшается с 8 до 4 dp. Кнопки занимают 32 dp и 48 dp в сенсорной раскладке, внутренние поля составляют 9 dp или 6 dp по бокам и 4 dp по вертикали. Текст после 160 dp и вложения после 126 dp прокручиваются отдельно. Подпись статуса, ответ и строка редактирования добавляют высоту. Весь блок прокручивается при ограничении родителя. Внешние поля и предел 760 dp задаёт только [AuroraAgentChat](../../../../composer/agent-chat/commonMain/AgentChat.kt).

## PRM-04. Фокус и движение

Повторите ввод при смене светлой и тёмной темы. Tab и Shift+Tab перемещают фокус без вставки табуляции. В поле видна каретка, обводка не усиливается. Статус объявляется через `LiveRegionMode.Polite`. При появлении экранной клавиатуры сфокусированный редактор запрашивает прокрутку в видимую область. Фактическое размещение зависит от хоста.

[chatIsland](../../../../composer/agent-chat/commonMain/ChatIsland.kt) сохраняет форму, непрозрачную поверхность и границу, включая промежутки между кнопками. [promptResize](../../../../motion/motion/commonMain/chat/PromptMotion.kt) перенаправляет пружину от текущего размера при новой правке. Для проверки установите в родительской теме `motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)` с импортами `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. Высота панели меняется сразу. [ChatIcon](../../../../composer/agent-chat/commonMain/ChatControls.kt) применяет общий профиль нажатия. Описание IME, перетаскивания и платформенных служб основано на обработчиках, Desktop-тесты выше используют программный ввод и локальные данные.

## Публичный API

[AuroraPromptComposer(state, onAction, modifier, services)](../commonMain/AuroraPromptComposer.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `state` | Диалог, попытка, черновик, выбор и история правок | `AgentChatState` | Да | — |
| `onAction` | Получает однократные действия, в том числе отправку, остановку, повтор файла и открытие источника | `(ChatAction) -> Unit` | Да | — |
| `modifier` | Ограничения и внешнее оформление панели | `Modifier` | Нет | `Modifier` |
| `services` | Провайдеры подсказок, файлов, диаграмм, HTML и времени | `ChatServices` | Нет | `ChatServices()` |
