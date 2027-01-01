# Агентский чат Aurora

[AuroraAgentChat](../commonMain/AgentChat.kt) встраивается в рабочую область, где пользователь ставит задачу, читает поступающий ответ, раскрывает ход работы, прикладывает контекст и отвечает на запросы агента. Для отдельного журнала без редактора подойдёт [AuroraStreamingText](../../../components/ai_chat/streaming_text/commonMain/AuroraStreamingText.kt). Идентификатор чата, история и права приходят из приложения.

[Спецификация UI/UX](https://chatgpt.com/space/page_70e57feca9488191b2a889cd3d7e0868#7d0648fc-50a1-4011-93a8-e9c505115c5f) · [Соответствие AI Studio](Reference.md) · [Примеры на Kotlin](../desktopTest/AgentChatArticleExamples.kt) · [Проверка движения](../visualTest/README.md)

При прокрутке сообщения проходят под верхней панелью настроек и редактором. [ChatViewport](../commonMain/ChatViewport.kt) размывает только ленту в пределах высоты панелей с переходом 32 dp. Туман цвета темы усиливается к краям в пределах 48 dp. В монохромной палитре этот эффект затрагивает только проходящие под панелями элементы. Пустой фон остаётся однотонным вплоть до края окна. Настройки, переход к последнему сообщению и поле ввода рисуются поверх тумана. В начале и конце истории отступы позволяют прочитать первую и последнюю строки.

Прокрутите ленту так, чтобы предыдущее сообщение частично уходило под верхнюю панель. Несколько раз раскройте и сверните этап нижнего ответа. [historyHeadroom](../commonMain/ChatViewport.kt) оставляет над видимой областью дополнительную полосу высотой с верхнюю панель. [Transcript](../commonMain/AgentChat.kt) компенсирует её внутренним отступом списка. [WorkHistoryFramesTest.openingLastStepKeepsPreviousMessageBehindToolbar](../desktopTest/WorkHistoryFramesTest.kt) на Desktop сравнивает пиксели под панелью и положение нажатой строки на каждом кадре в обеих темах.

Выделите текст в редакторе. Кнопка «Т» появляется рядом с выделением. Нажмите её или Shift+F10 для вызова меню форматирования. Esc закрывает меню.

### Верхняя панель

В [AgentBar](../commonMain/AgentBar.kt) верхняя строка показывает папку проекта, название диалога и список субагентов. Нажмите папку или название, чтобы прочитать их полностью. Если хост передал `onRename`, измените название и нажмите «Сохранить». Пустое имя недоступно. Выбор субагента открывает его историю и отправляет `ChatAction.OpenSubagent`. Стрелка назад или Esc возвращает в чат с прежним черновиком. При пустом списке или `showSubagents = false` островок скрыт.

Во второй строке слева расположен [выбор модели](../../../components/ai_chat/model_picker/docs/Specification.md), справа — доля использованного контекста. Нажмите шестерёнку. Меню показывает подтверждённый режим и дополнительные параметры текущего движка. При работе агента меню можно прочитать, но нельзя изменить режим. Пока движок подтверждает выбор, кнопка отправки и смена конфигурации недоступны. При отказе оставьте прежний `selected`, очистите `pending` и передайте `error`. После смены движка устаревший режим не показывается.

В [демо](Demo.kt) выберите «Планирование» и отправьте запрос. Появится план проверки релиза без вызовов инструментов. В режиме «Выполнение» агент последовательно запускает проверки и отдаёт результаты. По умолчанию видны названия вызовов, их вывод свёрнут. Нажмите на инструмент, чтобы следить за результатом. В настройках движка можно включить «Показывать вывод по мере выполнения» для автоматического раскрытия. Ручной выбор имеет приоритет. Параметры хранятся отдельно для каждого движка в пределах примера.

Отправьте «Ок». Как только в ленте появится сообщение со статусом `Delivery.Sending`, [AuroraAgentChat](../commonMain/AgentChat.kt) раскроет под ним «Размышления». [Строка ожидания](../commonMain/LazyTranscript.kt) существует только на экране. В истории её нет. При подтверждении [облачко пользователя](../../../components/ai_chat/chat_message/docs/Specification.md) плавно уменьшается. Первый ответ занимает место ожидания без повторного раскрытия, даже если его ID ещё не был известен при отправке. Ошибка и отмена убирают ожидание. [PendingReplyTest](../desktopTest/PendingReplyTest.kt) проверяет этот переход, повторную отправку и остановку на Desktop.

Если новый ответ со статусом `Running` пришёл без предварительного состояния отправки, он раскрывается один раз. Этапы и итоговый текст не запускают переход повторно. [ReplyGrowthTest](../desktopTest/ReplyGrowthTest.kt) проверяет промежуточные кадры и отключение движения в обеих темах.

В «AI mock» нажмите ▶. [LocalChat](Demo.kt) добавит первое сообщение агента при запуске. [replyArrival](../../../motion/motion/commonMain/chat/ChatMotion.kt) раскрывает его сверху вниз один раз. Когда приходят новые строки, [replyGrowth](../../../motion/motion/commonMain/chat/ChatMotion.kt) плавно меняет высоту. При отключённом движении размер применяется сразу. [TranscriptRows](../commonMain/LazyTranscript.kt) разбивает длинную историю на этапы и фрагменты вывода. Во время работы ширина ограничена доступным местом и 600 dp на компьютере или 632 dp на сенсорном устройстве. Верх и низ истории образуют общее скруглённое облачко. [ReplyGrowthTest](../desktopTest/ReplyGrowthTest.kt) проверяет границы до и после получения длинного вывода и появление ответа при переходе к виртуализации.

В сценарии «AI mock» нажмите воспроизведение. После запуска дочерних задач кнопка субагентов открывает список под собой. В начале списка находятся работающие и ожидающие, ниже — завершившие работу, включая остановленных и завершившихся с ошибкой. Статус меняется в открытом списке. Выберите строку для перехода к истории или закройте меню по Escape. Пока пользователь читает предыдущие сообщения, облачко показывает активность. Нажатие возвращает к последнему событию.

Ширина панели до 760 dp. На Desktop строки высотой 32 dp разделены промежутком 8 dp. При ширине панели менее 640 dp контекст и субагенты получают короткие подписи, менее 480 dp шестерёнка переходит в первую строку, менее 380 dp у проекта остаётся папка. Если длинные параметры модели не помещаются, их ряд прокручивается отдельно. [ChatTopBarTest](../desktopTest/ChatTopBarTest.kt) проверяет отсутствие пересечений, изменение названия, открытие настроек и возврат из подчинённого чата.

## Первый диалог

Поместите `AgentExample()` внутри `AuroraTheme` в контейнер с заданной высотой. Пример подтверждает доставку и сразу возвращает локальный ответ. В следующих фрагментах используются те же импорты.

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.delay
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.WorkEntry
import ru.aequicor.uikit.components.ai_chat.workMessage
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

@Composable
fun AgentExample() {
    val state = remember { AgentChatState("notes") }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.Send) {
            val turn = action.turn
            state.delivery(turn.attempt)
            state.receive(turn.attempt, 1, AgentMessage(turn.replyId, "Принято"))
        }
    }, header = ChatHeader(project = "Heartbeat-v2", title = "План релиза", contextPercent = 20))
}
```

Введите «Вопрос» и нажмите Enter. Должна появиться одна собственная реплика и ответ «Принято». [WidgetArticleTest.agentExampleAcceptsAndAnswersOnce](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) проверяет это на Desktop. Для перехода на новую строку используйте Shift+Enter. При активной подсказке Enter подтверждает её. Во время работы системного метода ввода редактор оставляет подтверждение композиции клавиатуре. Эти ветви разделены в [ChatEditor.key](../commonMain/editor/DocumentField.kt).

### Кто меняет состояние

Создайте один [AgentChatState](../commonMain/AgentChatState.kt) на `chatId`. Если ID может смениться, замените создание в первой строке `AgentExample` на `val state = remember(chatId) { AgentChatState(chatId) }`, добавив функции параметр `chatId: String`. Меняйте данные через методы состояния. В каждом сообщении сохраняйте уникальный ID.

| Событие | Что уже произошло в виджете | Ответ приложения |
| --- | --- | --- |
| `ChatAction.Send` | `send` проверил ввод, создал попытку и подготовил следующий черновик. | Отправить запрос. Для подтверждения использовать `delivery`, для ответа — `receive` с возрастающей ревизией. |
| Ошибка доставки | У отправленного сообщения показана причина. | В ветви отправки вместо подтверждения вызвать `state.delivery(turn.attempt, "Нет связи", retryAllowed = true)` только при разрешённом повторе. Блок с `receive` в этом случае пропустить. |
| `Stop` и `Resume` | Остановка запрошена однократно. Возобновление получило собственную попытку. | Подтвердить остановку через `receive` с `ReplyStatus.Stopped` либо сообщить `stopFailed`. Продолжение зависит от `canContinue` и правил повтора. |
| `Reconnect` | Лента и черновик доступны для чтения. | Сверить активный ход и очередь с источником. После восстановления вызвать `state.connection(null)`. |
| `OpenLink`, `OpenSource` | Пользователь активировал ссылку или недоступный в текущей ленте источник. | Проверить адрес и открыть его средствами приложения либо запросить исходную реплику. |

Изменение данных происходит до передачи разового действия в [ChatUi.emit](../commonMain/ChatUi.kt). Если метод состояния вернул `null`, отправлять внешний запрос не нужно. [ConversationTest.sendAndStopAreOnceOnlyAndLateUpdatesCannotCrossChats](../commonTest/ConversationTest.kt) и [retryKeepsBothTheOriginalAndTheCurrentDraft](../commonTest/ConversationTest.kt) проверяют разделение попыток, отказ от устаревших событий и сохранение следующего черновика на JVM.

## Самостоятельные компоненты

Откройте «Компоненты → AI-chat». В группе 15 основных компонентов и 9 отдельных элементов. Их можно использовать независимо от виджета. Импортируйте нужную функцию из пакета `ru.aequicor.uikit.components.ai_chat` и модели из `ru.aequicor.uikit.chat`. В каталоге можно менять свойства и копировать текущий вызов. Ссылки ведут к статьям с полным API и исходниками. Владельцем отправки, истории, подтверждений и черновика остаётся [AgentChatState](../commonMain/AgentChatState.kt). Список задач можно использовать как самостоятельный план.

| Назначение | Kotlin | ID |
| --- | --- | --- |
| [Вопросы и разрешения](../../../components/ai_chat/agent_request/docs/Specification.md) | `AuroraAgentRequest` | `agent-request` |
| [Вложение](../../../components/ai_chat/chat_attachment/docs/Specification.md) | `AuroraChatAttachment` | `chat-attachment` |
| [Код и diff](../../../components/ai_chat/chat_code/docs/Specification.md) | `AuroraChatCode` | `chat-code` |
| [Сообщение](../../../components/ai_chat/chat_message/docs/Specification.md) | `AuroraChatMessage` | `chat-message` |
| [Цитата](../../../components/ai_chat/chat_reference/docs/Specification.md) | `AuroraChatReference` | `chat-reference` |
| [Ответ на сообщение](../../../components/ai_chat/chat_reply/docs/Specification.md) | `AuroraChatReply`, `AuroraMessageReply` | `chat-reply` |
| [Подсказки в редакторе](../../../components/ai_chat/chat_suggestions/docs/Specification.md) | `AuroraChatSuggestions` | `chat-suggestions` |
| [Действия сообщения](../../../components/ai_chat/message_actions/docs/Specification.md) | `AuroraMessageActions` | `message-actions` |
| [Параметры модели](../../../components/ai_chat/model_picker/docs/Specification.md) | `AuroraModelPicker` | `model-picker` |
| [Редактор запроса](../../../components/ai_chat/prompt_composer/docs/Specification.md) | `AuroraPromptComposer` | `prompt-composer` |
| [Кнопка возврата в конец](../../../components/ai_chat/working_bubble/docs/Specification.md) | `AuroraWorkingBubble` | `working-bubble` |
| [Потоковый текст](../../../components/ai_chat/streaming_text/docs/Specification.md) | `AuroraStreamingText` | `streaming-text` |
| [Список задач](../../../components/ai_chat/todo_list/docs/Specification.md) | `TodoList` | `todo-list` |
| [Результат инструмента](../../../components/ai_chat/tool_result/docs/Specification.md) | `auroraToolResult` | `tool-result` |
| [Ход работы](../../../components/ai_chat/work_history/docs/Specification.md) | `AuroraWorkHistory` | `work-history` |

### Элементы

В Kotlin строки и панели находятся в пакете `ru.aequicor.uikit.components.ai_chat.items`. В каталоге откройте «Состав» на странице родительского компонента. Например, из «Хода работы» можно перейти к строке вызова и проверить наведение отдельно от прокрутки диалога.

| Назначение | Kotlin | ID |
| --- | --- | --- |
| [Этап работы](../../../components/ai_chat/items/work_step/docs/Specification.md) | `AuroraWorkStep` | `work-step` |
| [Строка вызова](../../../components/ai_chat/items/tool_call/docs/Specification.md) | `AuroraToolCall` | `tool-call` |
| [Thinking](../../../components/ai_chat/items/thinking/docs/Specification.md) | `AuroraThinking` | `thinking` |
| [Вывод инструмента](../../../components/ai_chat/items/tool_output/docs/Specification.md) | `AuroraToolOutput` | `tool-output` |
| [Пункт меню действий](../../../components/ai_chat/items/message_action_item/docs/Specification.md) | `AuroraMessageActionItem` | `message-action-item` |
| [Вариант модели](../../../components/ai_chat/items/model_option/docs/Specification.md) | `AuroraModelOption` | `model-option` |
| [Вариант ответа](../../../components/ai_chat/items/request_option/docs/Specification.md) | `AuroraRequestOption` | `request-option` |
| [Задача](../../../components/ai_chat/items/todo_item/docs/Specification.md) | `AuroraTodoItem` | `todo-item` |
| [Подсказка](../../../components/ai_chat/items/suggestion_item/docs/Specification.md) | `AuroraSuggestionItem` | `suggestion-item` |

## Пример работы агента

Компоновку задаёт [WORK-04. События одного ответа](../../../components/ai_chat/work_history/docs/Specification.md#work-04-события-одного-ответа). В состояниях «Идёт работа» и «Нет связи» [Examples.sample](Scenarios.kt) передаёт первое размышление, промежуточный итог и вызовы в одном сообщении. Раскройте «Размышления». Под текстом остаётся итог проверки плана, а линия продолжается до этапа «Проверка сборки».

Откройте «Виджеты → Агентский чат» и выберите «AI mock». Основа — [пример поиска по заметкам](https://chatgpt.com/space/page_5a07e047a7908191ae4a4ccdb95122c6). [NotesRun](../../../components/ai_chat/work_history/docs/NotesRun.kt) хранит 32 события инструментов и три предоставленных автором пояснения Thinking. В примере 11 этапов. [workMessage](../../../components/ai_chat/work_history/commonMain/WorkEntry.kt) группирует вызовы и Thinking между промежуточными итогами. Завершённый этап из одной строки на компьютере открывается напрямую, в том числе для субагента. Все вызовы, показанные команды и результаты локальны. Текст о 21 тесте относится к вымышленному проекту заметок.

1. Нажмите «Запустить» или проходите отдельные события стрелкой. На шестой позиции первый Thinking виден рядом с вызовами в этапе «План и субагенты». Раскройте вызовы, чтобы посмотреть задания двум помощникам. После ответа помощника по его кнопке доступна его история.
2. Приостановите выдачу и раскройте результат вызова. При возобновлении не повторяются уже выполненные действия. В отличие от паузы, кнопка остановки в самом редакторе завершает активную попытку. Продолжение использует новую попытку.
3. В журнале найдите ошибку теста пустой папки, исправление в diff, ошибку типов и повторный запуск. Посмотрите, как на одном сообщении меняется краткий текущий статус. Выберите 2× или 4× для ускорения.
4. Оставьте текст в редакторе, перейдите к итогу и перезапустите пример. Черновик и применённая конфигурация сохраняются, история примера начинается заново.

[NotesRunTest](../../../components/ai_chat/work_history/docsTest/NotesRunTest.kt) проверяет состав и порядок на всех шести языках. [NotesRunUiTest](../desktopTest/NotesRunUiTest.kt) проверяет паузу, переход к итогу, повтор и сохранность текста на Desktop при ширине 320 и 960 dp. Поставщик реальных ответов подключается через `onAction` и `AgentChatState.receive`, как в первом примере.

## Ответ внутри отправленного сообщения

В «Виджеты → Агентский чат» выберите «Ответ в ленте». Последний вопрос относится к раннему сообщению о проверке релиза. Нажмите фрагмент над текстом вопроса. Чтобы повторить переход, вернитесь к концу списка стрелкой. В «Компоненты → AI-chat → Ответ на сообщение» доступна сама строка. У отдельного сообщения прокруткой управляет приложение.

[`MessageContent`](../commonMain/MessageBubble.kt) ставит [`AuroraMessageReply`](../../../components/ai_chat/chat_reply/docs/Specification.md) под файлами и над текстом. Ссылка [`ChatDraft.replyTo`](../commonMain/ChatDraft.kt) хранит снимок. Вся строка ведёт к исходному сообщению. Выделение и копирование тела ответа не добавляют в него эту выдержку.

[`ChatUi.jump`](../commonMain/ChatUi.kt) выбирает источник в открытой переписке и раскрывает адресованный вызов. [`ReferenceNavigation.Follow`](../commonMain/messages/ReferenceNavigation.kt) учитывает обе панели и границы истории. Если реплика видна целиком, меняется только её фон. Для далёкой цели [`revealReference`](../../../motion/motion/commonMain/chat/ReplyNavigationMotion.kt) уточняет позицию после измерения. Очень длинная реплика открывается с начала. Подсветка включается при прибытии и держится 1,2 с. Затухание длится 300 мс. Во время ручной прокрутки, нового перехода и возврата к концу предыдущая команда отменяется. При уменьшенном движении сохраняется только пауза чтения.

Если исходная реплика удалена, снимок остаётся. Чат сообщает о недоступности и при наличии идентификатора передаёт хосту `ChatAction.OpenSource`. Загрузку отсутствующих данных выполняет приложение. Условия и ожидаемые результаты R19–R34 приведены в [спецификации Reply](../../../components/ai_chat/chat_reply/docs/Specification.md). Позицию списка и время появления подсветки на Desktop проверяет [`SentReplyJumpTest`](../../../components/ai_chat/chat_reply/desktopTest/SentReplyJumpTest.kt).

В «Диалоге» [сценарий](Scenarios.kt) передаёт команду сборки, тесты, проверку макета и размышление подряд. [workMessage](../../../components/ai_chat/work_history/commonMain/WorkEntry.kt) собирает один этап из четырёх событий. Чтобы увидеть два этапа, добавьте между событиями непустой текст агента. Правило действует и при [потоковой передаче](Demo.kt), и в [отдельной истории](../../../components/ai_chat/work_history/docs/Specification.md). Порядок строк и возврат из чата субагента проверяет [AgentChatFlowsTest.closeAndRestoreNestedHistory](../desktopTest/AgentChatFlowsTest.kt).

## Положение сообщений и движение

Вызовите `HistoryExample()` вместо первого примера. Здесь есть две реплики с отметками времени, один этап, вызов чтения и рассуждение.

```kotlin
@Composable
fun HistoryExample() {
    val state = remember {
        val reply = workMessage("reply", listOf(
            WorkEntry.Item(ToolEvent("review", "article.md", WorkStatus.Completed, ToolKind.Read,
                content = listOf(ToolContent.Text("Файл открыт"))), "Проверка"),
            WorkEntry.Item(ToolEvent("thought", "Размышления", WorkStatus.Completed, ToolKind.Think,
                content = listOf(ToolContent.Markdown("Сверяю **заголовок** и ссылки. Проверяю подписи. Уточняю формулировки.")))),
            WorkEntry.Text("answer", "Готово."),
        ), time = "14:06")
        AgentChatState(ChatSnapshot("review", listOf(
            UserMessage("question", ChatDraft("Всё готово?"), "14:02"),
            reply.copy(promptId = "question"),
        )))
    }
    AuroraAgentChat(state, {}, Modifier.fillMaxSize())
}
```

1. Сверьте статичные границы. Зазор между вопросом и ответом в стандартной настольной теме составляет 12 dp. Наведите указатель на текст ответа и дождитесь кнопки. Скрытая кнопка за границей ответа сама задержку не запускает.
2. Переведите мышь на кнопку. Меню раскрывается из её центра, не забирая фокус у черновика. Перейдите на «Развернуть полностью», затем выведите мышь из меню. Повторите открытие во время закрытия. Должна остаться одна панель. [MessageHoverArea](../commonMain/messages/MessageHoverArea.kt) связывает области реплики и кнопки. [MessageMenuPosition и ChatMenu](../commonMain/ChatControls.kt) учитывают направление текста, место сверху и снизу и видимые границы контейнера.
3. Нажмите заголовок «Ход работы» и сразу повторите нажатие. Держите мышь в той же точке. Верхняя граница заголовка не должна уйти из-под курсора. Этап и результат инструмента переключаются независимо. У результата сохраняются доступные действия копирования.
4. Откройте «Проверка» и «Размышления». Краткий текст разворачивается в том же месте. При последующем закрытии этапа край движется по строкам, а итог остаётся под заголовком. Такой же переход работает через Enter и пробел, когда заголовок в фокусе.
5. Прокрутите ленту вручную во время перехода. Якорь освобождается. При чтении старых сообщений видно действие возврата к концу. У места перехода в прокрутку не должна появляться одноцветная вспышка.
6. Прокрутите историю вверх во время работы агента. При наведении три движущиеся точки сменяются стрелкой вниз. Уведите указатель и дождитесь окончания работы. Стрелка появится сразу и останется видимой. В истории субагента кнопка отражает его собственный статус. На широком экране кнопка находится сбоку у края чата, на узком — над панелью ввода. Нажатие в любом состоянии плавно прокручивает ленту к последней реплике. Ручная прокрутка прерывает движение. Слежение за ответом возобновляется только в конце ленты. При отключённых анимациях переход мгновенный.

[MessageFrame](../commonMain/MessageBubble.kt), [WorkHistory](../../../components/ai_chat/work_history/commonMain/WorkHistory.kt), [ReasoningBody](../../../components/ai_chat/items/thinking/commonMain/ReasoningBody.kt) и [DisclosureViewport](../../../motion/motion/commonMain/chat/DisclosureAnchor.kt) отвечают за раскрытие и удержание позиции. Когда над ответом достаточно свободного места, заголовок появляется над ним. Если он закрыл бы текст или время вопроса, ему временно выделяется собственная строка. Если сверху мешает панель настроек, подъём вопроса ограничивается доступным местом. Это определяется по измеренным размерам в [headingPlacement](../commonMain/messages/MessageInteraction.kt). Фокусный заголовок сохраняет доступность при отключённом движении.

Проверки Desktop — [ConversationMotionTest.thePromptRemainsReadableAsTheHeadingComesAndGoes](../desktopTest/ConversationMotionTest.kt) проверяет шесть ширин, время вопроса и возврат к исходным границам. [DisclosureAnchorTest.controlsStayUnderPointer](../desktopTest/DisclosureAnchorTest.kt) измеряет положение каждого нажатого уровня по кадрам. [WorkHistoryFramesTest.renderedFrames](../desktopTest/WorkHistoryFramesTest.kt) отслеживает текст, фон и шаг перемещения. [hoveringTheMenuPreservesDraftFocusAndReversesBeforeTheExitEnds](../desktopTest/MessageHoverTest.kt) проверяет фокус, повторное открытие и Escape.

### Изменение данных во время анимации

- **CHAT-04.** Если последнее действие стало недоступно во время показа меню, [ChatMenu](../commonMain/ChatControls.kt) сразу убирает цель нажатия. Панель заканчивает закрытие там, где её открыли. При возвращении действия для открытия меню требуется новое нажатие или наведение. В первом примере оставьте у ответа только текст, откройте меню и замените текст пустой строкой через [updatePresentation](../commonMain/AgentChatState.kt). После возврата текста меню должно оставаться закрытым. [AutomaticMotionTest.revokingTheLastActionClosesTheMenuOnceWithoutReopeningIt](../desktopTest/AutomaticMotionTest.kt) на Desktop проверяет положение панели, отсутствие кнопки во время закрытия и повторное открытие.
- **CHAT-06.** В `HistoryExample` передайте в `details` размышления Markdown с абзацем и блоком кода. На ширине 320 dp откройте размышление, затем закройте. Высота [ReasoningBody](../../../components/ai_chat/items/thinking/commonMain/ReasoningBody.kt) должна учитывать измеренную высоту блока вплоть до последнего кадра. Если для короткого имени и статуса вызова мало места, [ToolLabels](../../../components/ai_chat/tool_result/commonMain/ToolControls.kt) убирает подпись типа операции. Само имя остаётся на месте. [AutomaticMotionTest.reasoningWithEmbeddedBlocksDoesNotJumpAtEitherEnd](../desktopTest/AutomaticMotionTest.kt) на Desktop измеряет траекторию следующей строки, положение заголовка и перенос имени при наведении на ширине 320 и 880 dp.

## Выделение, ответ и цитата

После импорта из первого примера вызовите `QuoteExample()`. Карточка хранит исходный фрагмент, ID и подпись автора.

```kotlin
@Composable
fun QuoteExample() {
    val state = remember {
        val source = AgentMessage("source", "Готов **первый** раздел.")
        val quote = MessageReference(source.id, "**первый**", "Агент")
        val draft = ChatDraft("Сверим раздел\n").quote(quote)
        AgentChatState(ChatSnapshot("edit", listOf(source), draft))
    }
    AuroraAgentChat(state, {})
}
```

Для собственной цитаты выделите часть реплики и выберите «Цитировать» в контекстном меню. При протягивании по заголовку текст выделяется, а история сохраняет состояние. Ctrl или ⌘ позволяет объединять несколько фрагментов. Без выделения доступно действие «Ответить», которое заполняет `replyTo` отдельно от текста. При успешном выборе фокус запрашивается у редактора. Подсветка пункта после правого клика перемещается стрелками, Home и End. Escape закрывает меню. При открытии с клавиатуры через кнопку фокус возвращается к ней.

Вставьте текст до и после карточки, удалите её целиком и отмените действие. В `ChatDraft.text` каждой цитате соответствует один `QuoteMarker`. Поле `markdown` даёт текстовую версию. Для обычных вставок используйте `replace`, для карточки — `quote`. Отправка только цитаты зависит от `quoteOnly`. Нажмите цитату после закрытия источника. Чат раскрывает нужный этап и выделяет фрагмент. При отсутствии сообщения снимок сохраняется, а приложению передаётся `OpenSource`.

Для проверки клавиатуры откройте [цитату в черновике](../../../components/ai_chat/chat_reference/docs/Specification.md). Стрелки попадают сначала на край цитаты, потом на противоположный край и в соседнюю строку. Ввод добавляет текст с выбранной стороны. Нажмите Ctrl+A или ⌘A. Изменяйте выделение с Shift и четырьмя стрелками. Сравните одинаковые положения при движении в обе стороны. Начало диапазона сохраняется. Маркеры форматирования не меняют ширину строки, цитата и код внутри неё входят в общее выделение.

[Проверка диапазонов](../desktopTest/QuoteDragRegressionTest.kt) сравнивает быстрый и медленный проход мышью. [Проверка заливки](../desktopTest/QuoteSelectionPaintTest.kt) сверяет пиксели при движении стрелками. [Проверка в браузере](../../../../../scripts/web-tests/interaction-quotes.mjs) выполняет копирование и вырезание в изолированном буфере.

Источник поведения — [ChatDraft.splice](../commonMain/ChatDraft.kt), [messageOptions](../commonMain/messages/MessageActions.kt), [ReferenceNavigation.Follow](../commonMain/messages/ReferenceNavigation.kt) и [ChatMenu](../commonMain/ChatControls.kt). [MessageActionsTest.separateCtrlSelectionsBecomeOneUndoableEditAtTheCaret](../desktopTest/MessageActionsTest.kt), [draggingAHeadingSelectsButClickingItToggles](../desktopTest/MessageActionsTest.kt) и [jumpReopensOnlyTheRequestedOutputAndRetainsDraft](../desktopTest/MessageActionsTest.kt) проверяют эти ветви на Desktop. [keyboardNavigationLightsTheChosenRowAfterARightClick](../desktopTest/MessageHoverTest.kt) сверяет заливку и результат Enter. В браузере [chat-hover.mjs](../../../../../scripts/web-tests/chat-hover.mjs) дополнительно проверяет физическое возвращение фокуса в поле.

## Поток данных, остановка и итог

Вызовите `StreamExample()`. Задержки задают только расписание демонстрационных данных. Между обновлениями можно готовить следующий запрос.

```kotlin
@Composable
fun StreamExample() {
    val turn = remember { ChatTurn(ChatAttempt("stream", 1), "ask", "reply") }
    val state = remember {
        AgentChatState(ChatSnapshot("stream", listOf(
            UserMessage("ask", ChatDraft("Что осталось?")),
            AgentMessage("reply", status = ReplyStatus.Running, interim = "Проверяю ссылки"),
        ), turn = turn))
    }
    LaunchedEffect(state) {
        delay(480)
        state.receive(turn.attempt, 1, AgentMessage("reply", "План **готов**.",
            status = ReplyStatus.Running))
        delay(480)
        state.receive(turn.attempt, 2, AgentMessage("reply", "План **готов**. Осталось ревью."))
    }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.Stop) {
            state.receive(action.attempt, 3, AgentMessage("reply", status = ReplyStatus.Stopped))
        }
    })
}
```

В первом запуске дождитесь конца. Слово «готов» должно быть выделено, промежуточная активность сменится готовым ответом. Во втором запуске нажмите остановку до первого обновления. Подтверждается другая ревизия со статусом `Stopped`. Запоздалые обновления завершённого хода игнорируются. Переход из ленты событий в итог использует измеренную высоту живого блока. При открытом инструменте не должны одновременно появляться два полных блока.

Откройте «Анимация → Два размышления», чтобы рассмотреть смену этапов покадрово. При появлении промежуточного итога заголовок затухает, первая строка поднимается, а кольцо становится закрашенным кружком. Второй активный этап получает своё фиолетовое кольцо. Если движок не передал содержательное название, чат выбирает нейтральную подпись из [общего пула](../../../components/ai_chat/work_history/docs/Specification.md#название-и-индикатор-активного-этапа).

Выберите состояние «Два размышления». В [LocalChat](Demo.kt) над первым размышлением видно название «Проверка заголовка» с фиолетовым кольцом и анимированным троеточием. Когда приходит промежуточный итог о ширине 320 dp, заголовок плавно исчезает. У завершённого размышления остаётся закрашенный кружок. Следующий этап «Темы и язык» получает такой же фиолетовый индикатор на всё время работы. Оба размышления раскрываются независимо. После завершения откройте «Ход работы» и проверьте порядок двух размышлений и итога между ними. [Examples.doubleThinking](Scenarios.kt) передаёт их в одном сообщении с постоянными идентификаторами. Этот порядок и повторное раскрытие проверяет [AgentChatFlowsTest.twoThoughtsKeepTheirSummaryAndFoldTogether](../desktopTest/AgentChatFlowsTest.kt) на Desktop.

В примере «Потоковый текст» дождитесь завершения ответа. Если в [AgentMessage](../commonMain/ChatModel.kt) передан непустой `interim` без этапов, [MessageBubble](../commonMain/MessageBubble.kt) сворачивает размышления вместе с историей. Наведите указатель на ответ и откройте «Ход работы». Нажмите «Размышления», чтобы прочитать весь текст. Итог остаётся виден один раз. При отключённом `showTools` размышления остаются в сообщении. [Desktop-тест messageUsesTheSameFormattedLogAndKeepsItsAnswer](../../../components/ai_chat/streaming_text/desktopTest/StreamingTextTest.kt) проверяет сворачивание, повторное открытие и сохранность черновика.

Виджет использует [AuroraStreamingText](../../../components/ai_chat/streaming_text/commonMain/AuroraStreamingText.kt). Для журнала применяется режим `Activity`, для основного ответа — `Response`. В редакторе чата новые слова проявляются в итоговой разметке. Продолжение уже показанного слова не начинает переход заново. [WordReveal](../../../motion/motion/commonMain/streaming/WordReveal.kt) ограничивает анимируемый хвост 80 символами. В стандартном профиле проявление занимает 112 мс, сдвиг старта соседних слов не превышает 28 мс, задержка новой группы ограничена 90 мс.

[AutomaticMotionTest](../desktopTest/AutomaticMotionTest.kt) проверяет сохранение геометрии и яркости старого текста в `aFormattedChunkIsLaidOutOnceWhileItsNewWordsFadeIn`, обмен высотой при завершении в `completionExchangesHeightWithTheFinalAnswerWithoutABounce` и одновременное добавление событий в `newEventsArriveTogetherAndNeverReplayWhenOnlyTheLabelChanges`. [ReadingPositionTest.readerKeepsTheSameLineWhenAnotherTurnStreamsAndTheControlsGrow](../desktopTest/ReadingPositionTest.kt) сверяет положение читаемого сообщения при изменении соседнего хода и редактора.

### Клавиатура и мышь

В [спецификации редактора запроса](../../../components/ai_chat/prompt_composer/docs/Specification.md) разобраны 142 сценария.
Сценарии P01–P40 отдельно описывают выделение через цитату в обе стороны обычным движением мыши, удержанием второго нажатия и щелчком с Shift. В [спецификации ответа](../../../components/ai_chat/chat_reply/docs/Specification.md) сценарии R01–R18 проверяют закреплённый источник, его закрытие, отправку и правку ответа.
Там указаны начальный текст, клавиши или жест, результат и границы применимости для каждой платформы.
Проверьте одну и ту же последовательность в отдельном поле и здесь.
Для выделения слов на Mac используйте Option+Shift+← или →, в Windows и Linux — Ctrl+Shift+← или →.
Команда из меню «Форматирование» применяется к выделению на момент нажатия кнопки меню.

## Подсказки в редакторе

Вызовите `EditorServicesExample()`. Поставьте каретку сразу после `@`. После поиска проверьте название и категорию, подтвердите Enter и продолжите ввод. Первый Enter выбирает подсказку. Отправка доступна после закрытия списка.

```kotlin
@Composable
fun EditorServicesExample() {
    val source = remember {
        CompletionSource(setOf('@', '/')) { query ->
            listOf(CompletionItem("doc", "Документ", "Ссылки",
                CompletionAction.Insert("${query.trigger}документ ")))
        }
    }
    val state = remember { AgentChatState(ChatSnapshot("hints", draft = ChatDraft("@"))) }
    AuroraAgentChat(state, {}, services = ChatServices(completions = listOf(source)))
}
```

[findCompletion](../commonMain/Completions.kt) проверяет границу токена и каретку. Выделение диапазона, незавершённая композиция клавиатуры, символ внутри слова, фрагмент кода и адрес Markdown-ссылки могут подавлять вызов. Если символ объявили несколько источников, [ChatEditor](../commonMain/editor/DocumentField.kt) использует первый подходящий. [CompletionPopup](../commonMain/editor/Suggestions.kt) показывает ожидание, пустой ответ, ошибку с повтором или список. Стрелки перемещают выбор по кругу. Escape закрывает подсказки. При смене запроса старый результат не должен вставляться.

В параметре `action` у `CompletionItem` попробуйте по очереди `CompletionAction.Link("https://example.org")` и `CompletionAction.Custom("open", "ссылка")`. Для прикрепления передайте `CompletionAction.Attach(ChatFile("a", "a.txt", "text/plain", "abc".encodeToByteArray()))`. Добавьте в `onAction` обработку `OpenLink` и `Completion`, если нужна реакция приложения. Последствия системного открытия проверяются с реальной интеграцией. [AgentChatFlowsTest.autocompleteDoesNotSendOnEnter](../desktopTest/AgentChatFlowsTest.kt) и [WidgetArticleTest.theOtherArticlesRenderTheirPublishedExamples](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop проверяют выбор и фокус. [ConversationTest.completionInsideAWordReplacesOnlyTheMatchingToken](../commonTest/ConversationTest.kt) сверяет диапазон замены.

## Диаграммы и исходник

Вызовите `DiagramExample()` без аргументов. Исходный текст остаётся доступным. Затем подключите реализацию интерфейса, возвращающую изображение. Для проверки сбоя передайте `DiagramRenderer { _, _ -> error("Схема недоступна") }`.

```kotlin
@Composable
fun DiagramExample(renderer: DiagramRenderer? = null) {
    val document = "```mermaid\nflowchart LR\nA --> B\n```"
    val state = remember {
        AgentChatState(ChatSnapshot("diagram", listOf(AgentMessage("graph", document))))
    }
    AuroraAgentChat(state, {}, services = ChatServices(diagrams = renderer))
}
```

[DocumentCard и Diagram](../commonMain/editor/ChatBlocks.kt) показывают отрисовку только при доступном обработчике. Чтобы проверить PlantUML, замените язык и тело блока в `document`. Для редактирования вместо сообщения передайте `ChatSnapshot("diagram", draft = ChatDraft(document))`. Проверьте возврат от исходника к просмотренной версии. [MarkdownDocumentTest.tablesAndFencesAreIndependentOfQuoteHeights](../commonTest/MarkdownDocumentTest.kt) проверяет независимую разметку блоков на JVM. Галерея содержит [локальный пример отрисовки](DiagramSample.kt). На Desktop [WidgetArticleTest.diagramKeepsItsSourceWhileRenderingAndAfterARetry](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) проверяет ошибку, повтор, набор текста во время асинхронного ожидания и переключение к исходнику без потери черновика. Рендерер в тесте подставной. Разбор синтаксиса диаграмм выполняет подключённый движок.

## Файлы и изображения

Вызовите `FilesExample()`. В редакторе появится `note.md`. Выберите его, откройте доступный просмотр и закройте его. Прикрепите второй файл через кнопку добавления и удалите один. Оставшийся файл и текст не должны измениться.

```kotlin
@Composable
fun FilesExample() {
    val files = rememberChatFileAccess()
    val state = remember {
        val rules = ChatCapabilities(maxFileBytes = 1_000_000, attachmentOnly = true)
        AgentChatState(ChatSnapshot("files", capabilities = rules)).apply {
            attach(ChatFile("doc", "note.md", "text/markdown", "# План".encodeToByteArray()))
        }
    }
    AuroraAgentChat(state, {}, services = ChatServices(files = files))
}
```

| Условие | Ожидаемое поведение |
| --- | --- |
| Подготовка | При известном прогрессе отображается доля. Отрицательное значение означает неопределённую длительность. Отправка ждёт завершения подготовки. |
| Ошибка типа или размера | Установите в `rules` значение `maxFileBytes = 1` и запустите заново. Ошибка должна относиться к файлу. Для повтора нужен доступный источник. |
| Только вложение | Переключите `attachmentOnly` на `false`. Без текста или другого достаточного содержимого отправка заблокирована. |
| Отложенное чтение | Укажите `allowDeferredReading = true`, `inlineImageBytes` и источник, сохраняющий доступ к изображению. Если нужна ссылка и нет права её передать, показывается ошибка. |
| Разметка изображения | Выберите доступное изображение, кадрируйте, добавьте метку и сохраните копию. Поворот, отмена, повтор и выбор размера меняют рабочую версию. Исходник сохраняется. |

Правила проверяет [ChatFile.issue](../commonMain/ChatFiles.kt). Наличие каждой системной операции зависит от [ChatFileAccess](../commonMain/ChatFiles.kt). Сравните функции `rememberChatFileAccess` для [Desktop](../jvmMain/ChatFileAccess.desktop.kt), [Android](../androidMain/ChatFileAccess.android.kt) и [Web](../webMain/ChatFileAccess.web.kt). Установка `services = ChatServices()` не даёт системного выбора. Разбор файла, диалоги и возврат реализованы в [AttachmentDialogs](../commonMain/files/Attachments.kt) и [ImageEditDialog](../commonMain/image/ImageEditDialog.kt). [AgentChatFileTest.editAttachmentAndSaveASeparatePng](../desktopTest/AgentChatFileTest.kt) и [failedReadCanRetryWithoutDisturbingOtherFilesOrTheDraft](../desktopTest/AgentChatFileTest.kt) проверяют копию и повтор чтения на Desktop. [ImageEditingTest.imageEditingDoesNotMutateOriginalOrLoseUndo](../commonTest/ImageEditingTest.kt) проверяет сохранность данных на JVM.

## Вопросы и разрешения

Откройте `RequestExample()`. Выберите RU и отправьте ответ. После подтверждения виден отдельный запрос на изменение файла. Для проверки выберите «Отклонить». В примере `Accepted` обозначает получение выбранного решения, в том числе отказа.

```kotlin
@Composable
fun RequestExample() {
    val state = remember {
        AgentChatState("questions").apply {
            enqueue(AgentRequest(RequestKey("editor", "lang"),
                questions = listOf(ChatQuestion("language", "Какой язык?", listOf("RU", "EN")))))
            enqueue(AgentRequest(RequestKey("editor", "write"),
                permission = PermissionDetails("Обновить файл", target = "note.md",
                    decisions = mapOf("allow" to "Разрешить", "deny" to "Отклонить"))))
        }
    }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.Submit) {
            val replies = action.answers.associate { it.key to AnswerResult(RequestOutcome.Accepted) }
            state.receipt(action.attempt, replies)
        }
    })
}
```

В [AgentRequest](../commonMain/Requests.kt) задаётся группа вопросов либо одно разрешение. Повторяющиеся идентификаторы вопросов в одной группе недопустимы. Для свободного ввода передайте вопрос без вариантов. У `multiple = true` доступно несколько отметок. Необязательное поле можно пропустить. Обязательное поле должно получить ответ до отправки. Действия выбора, предыдущего и следующего шага работают с одной очередью в [RequestPanel](../commonMain/RequestPanel.kt).

В примере замените `AnswerResult(RequestOutcome.Accepted)` на `AnswerResult(RequestOutcome.Unknown)`. Повторная отправка до сверки не разрешена. При частичном результате подтверждённые ответы не входят в повторный пакет. После восстановления используйте `RequestQueue.restoring()` и `confirmActive` по сигналу источника. Закрытие чата, переход назад или истечение срока не являются разрешением.

[WidgetArticleTest.answeringDoesNotSilentlyGrantPermission](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) на Desktop проходит оба шага с явным отказом. [RequestQueueTest.partialReceiptAndUnknownOutcomeNeverResendAcceptedAnswers](../commonTest/RequestQueueTest.kt) и [restoreRequiresConfirmationAndExpiryDoesNotImplyConsent](../commonTest/RequestQueueTest.kt) проверяют эти ограничения на JVM.

При разрыве соединения незавершённая отправка переходит в `RequestOutcome.Unknown`. Восстановление связи само по себе не подтверждает доставку. Сначала передайте квитанцию или проверьте состояние. [RequestDeliveryTest](../commonTest/RequestDeliveryTest.kt) проверяет обработку прерывания и поздних ответов на JVM.

## Настройки

Откройте `SettingsExample()`. Выберите большую модель и примените. В примере подтверждение локальное. Движок фиксирован. При наличии нескольких режимов рассуждения передайте их в `ChatModel.reasoning`. Во время хода доступен просмотр действующих параметров.

```kotlin
@Composable
fun SettingsExample() {
    val state = remember {
        val settings = ChatSettings(
            applied = ChatConfiguration("local", "small"),
            engines = listOf(ChatEngine("local", "Локально", listOf(
                ChatModel("small", "Малая"), ChatModel("large", "Большая"),
            ))),
            fixedEngine = true,
        )
        AgentChatState(ChatSnapshot("settings", settings = settings))
    }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.ApplySettings) state.settingsApplied(action.attempt)
    })
}
```

В ветви `ApplySettings` передайте `state.settingsApplied(action.attempt, "Нет связи")` для проверки отказа. Подтверждённый вариант должен сохраниться. Встроенная панель [ChatSettingsPanel](../commonMain/ChatSettingsPanel.kt) использует тот же [пошаговый селектор](../../../components/ai_chat/model_picker/docs/Specification.md), что и пример AI-chat. В примере с фиксированным движком доступна модель. «Большая» без уровней приводит к шагу с кнопкой «Применить». Передайте `listOf("Стандартное", "Расширенное")` третьим аргументом `ChatModel` для модели «Большая» и откройте её. Выбор «Расширенное» сразу запрашивает применение. Возврат к модели и Escape до выбора сохраняют исходную конфигурацию. [AgentChatState.configure и settingsApplied](../commonMain/AgentChatState.kt) связывают подтверждение с попыткой. [AgentChatFileTest.narrowDialogSupportsSettingsAndEscape](../desktopTest/AgentChatFileTest.kt) проверяет выбор модели из ленты при ширине 320 dp. [ModelPickerTest](../../../components/ai_chat/model_picker/desktopTest/ModelPickerTest.kt) на Desktop проверяет возврат фокуса, прямой вход на шаг, очистку выбора при отмене, фиксацию параметров, ожидание подтверждения и повтор после ошибки.

## Дочерний диалог

Откройте `SubagentExample()`, раскройте ход и этап и нажмите «Проверка ссылок». После просмотра вернитесь назад. Положение родительской ленты и подготовленный текст сохраняются.

```kotlin
@Composable
fun SubagentExample() {
    val state = remember {
        val child = ChatSubagent("sub", "Проверка ссылок", WorkStatus.Completed,
            history = listOf(AgentMessage("status", "Все адреса доступны.")))
        val result = workMessage("answer", listOf(
            WorkEntry.Item(ToolEvent("step", "Чтение ссылок", WorkStatus.Completed, subagentId = child.id), "Проверка"),
            WorkEntry.Text("result", "Ссылки проверены."),
        ))
        AgentChatState(ChatSnapshot("main", listOf(result), subagents = listOf(child)))
    }
    AuroraAgentChat(state, {})
}
```

В [Transcript и SubagentHeader](../commonMain/AgentChat.kt) дочернее представление имеет отдельную позицию. При `history = null` источник ещё не предоставил историю. Обработайте `ChatAction.OpenSubagent` и передайте `state.subagent(...)` с данными, ошибкой или готовым результатом. Пустой список означает завершённую пустую загрузку. Редактор основного чата в дочернем просмотре не показывается. Согласованные запросы дочернего агента могут требовать ответа. [AgentChatFlowsTest.closeAndRestoreNestedHistory](../desktopTest/AgentChatFlowsTest.kt) проверяет переход и возврат. [WidgetArticleTest.theOtherArticlesRenderTheirPublishedExamples](../../../../../desktopApp/src/test/kotlin/ru/aequicor/WidgetArticleTest.kt) открывает дочернюю историю и находит переданный результат.

Если приложение убирает выбранного субагента или отключает их показ, [AuroraAgentChat](../commonMain/AgentChat.kt) возвращает основной диалог. При восстановлении списка субагент сам не открывается. [ChatHandoffTest](../desktopTest/ChatHandoffTest.kt) на Desktop проверяет одинаковые ID в дочерней и основной истории, переход к источнику и сохранение текста.

## Тема и уменьшение движения

Добавьте `ReducedExample()` в тот же файл, где определён `HistoryExample()`. Для сопоставления вызовите обычный и сокращённый варианты по очереди.

```kotlin
@Composable
fun ReducedExample() {
    val off = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO)
    AuroraTheme(ThemeMode.AuroraDark, motion = off, palette = AuroraPalette.Monochrome) {
        HistoryExample()
    }
}
```

На компьютере задержка наведения остаётся. После неё доступ к истории и меню появляется сразу. При клике раскрытие доходит до назначения без промежуточных размеров. Для светлого варианта используйте `ThemeMode.AuroraLight`, для цветного — `AuroraPalette.Classic`. Подложку можно задать через `backdropColor`. При `Color.Unspecified` используется фон палитры. В режиме Monochrome проверьте однотонную поверхность и состояния diff и ошибки. Цвет у статуса дублируется знаком или текстом.

[ChatMotion](../../../motion/motion/commonMain/chat/ChatMotion.kt), [MessageMenuMotion](../../../motion/motion/commonMain/chat/MessageMenuMotion.kt) и [WorkSectionMotion](../../../motion/motion/commonMain/chat/WorkSectionMotion.kt) используют родительский профиль. На Desktop [aDisabledMotionProfileSkipsTheMorphButRetainsTheHoverDelay](../desktopTest/MessageHoverTest.kt) сверяет начало и конец показа. [reversingTheBadgeDoesNotReplayItsDelayOrFlash](../desktopTest/AutomaticMotionTest.kt) измеряет прозрачность и сохранность координат во всех четырёх вариантах оформления.

## Платформы и способы ввода

| Сценарий | Путь и наблюдение | Проверка |
| --- | --- | --- |
| Desktop | Наведение на реплику открывает доступ к кнопке, перенос указателя в панель сохраняет её. Выделение одного слова, правый клик и «Цитировать» возвращают ввод в редактор. | [AgentChatInteractionTest.secondaryClickQuotesOnlyTheSelectedTextAndEscapeReturnsFocus](../desktopTest/AgentChatInteractionTest.kt) сверяет выделение и фокус при закрытии кнопочного меню. |
| Телефон | В узкой области удерживайте текст и отпустите палец. Скролл отменяет запрос меню. Доступ к истории остаётся видимым. | [messageHold](../commonMain/MessageBubble.kt) и [message_actions.py](../../../../../scripts/android-tests/message_actions.py) проверяют удержание, отмену и позицию заголовка на эмуляторе Android. |
| Браузер | Нажмите в редакторе пером, введите строку и откройте меню касанием. Переключите тему и размер окна, затем вернитесь к черновику. | [chat-pointer.mjs](../../../../../scripts/web-tests/chat-pointer.mjs) и [message-actions.mjs](../../../../../scripts/web-tests/message-actions.mjs) проверяют ввод, меню, Escape, буфер, цитирование и изменение размера в Chromium с JS и Wasm. |
| Два представления | Передайте один объект состояния двум экземплярам. Измените ответ на вопрос в одном и откройте второй. Затем сравните с другим ID чата. | [AgentChatInteractionTest.twoInstancesShareTheRequestButDifferentChatIdsRemainIndependent](../desktopTest/AgentChatInteractionTest.kt) проверяет общий запрос и изоляцию разных чатов на Desktop. |

## Условия приёмки

Эти требования действуют для виджета в песочнице Aurora UI Kit. Номера CHAT-01–CHAT-42 совпадают с разделом «Требования и проверка» в каталоге. Описания прежних экранов ниже дают контекст. При расхождении с ними для первой версии применяются требования из этого раздела.

Поведение сверяется с AI Studio в Heartbeat-v2, ревизия `ab60c260`. Основания для измерений — [лента](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraHistory.kt), [отступы и удержание позиции](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraHistoryReflow.kt), [появление кнопок](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraMessageReveal.kt), [движение меню](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/designsystem/compose/components/src/commonMain/kotlin/io/github/aequicor/heartbeat/designsystem/components/HbMenuMotion.kt), [история](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraWorkAccess.kt) и [события](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraWorkEvent.kt). Значения времени приведены для стандартного профиля Aurora. Для отдельного потока ориентиром служит [Agent Activity](https://beui.dev/components/agents/agent-activity). Ввод цитат сверяется с [редактором AI Studio](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraReferenceEditor.kt) и [обработкой позиций в тексте](https://github.com/aequicor/Heartbeat-v2/blob/ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47/features/ai-studio/ui/compose/src/commonMain/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components/AuroraQuoteEditorBuffer.kt).

### Поведение сообщений и движение

| Требование | Поведение | Как проверить |
| --- | --- | --- |
| **CHAT-01** Границы виджета | В первой версии поставляется самостоятельный `AuroraAgentChat` в песочнице Aurora UI Kit. Поддерживаются Desktop, Android и Web на JavaScript и WebAssembly. За основу берётся чат AI Studio из Heartbeat-v2. | Открыть «Виджеты → Агентский чат» с локальными данными. Демонстрация не требует учётной записи или подключения к модели. Перенос в приложение выполняется отдельно. |
| **CHAT-02** Реплики | Вопрос выровнен вправо, ответ влево. В стандартной теме промежуток от нижней границы вопроса до верхней границы свёрнутого ответа равен 12 dp на компьютере и 14 dp на сенсорном экране. Между связанными репликами одного типа на компьютере — 8 dp. Скрытый заголовок истории не занимает строку. Отступ сверху под одной левой панелью составляет 12 dp. При наличии счётчика или меню субагентов справа предусмотрено место для подъёма вопроса. Над нижней панелью на Desktop остаётся 16 dp. | Сначала сравнить статичную разметку, затем переходы. Проверить короткую и многострочную пары. Наведение не расширяет ответ. Время стоит у последней строки при наличии места, иначе переходит в нижнюю строку без наложения. |
| **CHAT-03** Кнопка действий | На компьютере задержка в 500 мс начинается над самой репликой. Круг диаметром 24 dp находится в области нажатия 32 dp. Появление и уход занимают по 220 мс. При возврате до завершения исчезновения новый переход занимает полные 220 мс с фактической прозрачности без повторной задержки. | Пройти по пустому месту у скрытой кнопки, затем по сообщению. Дождаться появления, выйти и вернуться в середине затухания. Не должно быть скачка, повторной задержки или мерцания. |
| **CHAT-04** Меню | У ответа кнопка справа, у своей реплики слева. Панель разворачивается из кнопки за 160 мс, радиус меняется с 12 до 8 dp. Подписи проявляются на последней четверти перехода. Правый клик открывает контекстное меню у точки нажатия за 220 мс. | Без клика пройти от текста через кнопку к обоим пунктам. Меню остаётся открытым на всём пути, не забирает фокус у редактора и закрывается при уходе. Проверить края, возврат во время закрытия и отсутствие второй панели. При отзыве последнего действия оно сразу недоступно. Панель заканчивает закрытие в исходной позиции. |
| **CHAT-05** Сворачивание | Во время работы весь ход открыт. После завершения остаётся итог. Размышления сворачиваются в «Ход работы» даже без других этапов. В этом случае заголовок не содержит счётчика. На компьютере «Ход работы» появляется над ответом при наведении. После ухода он остаётся на 500 мс для возврата. На сенсорном экране доступ к истории виден сразу. | При раскрытии и закрытии заголовок, этап, вызов или заголовок потока остаётся под точкой нажатия с допуском 1 физический пиксель. Быстро нажмите несколько раз на надпись «Ход работы». Текст и фон остаются неизменными во время нажатия и при отпускании. Протягивание мышью выделяет текст. [WorkHistoryFramesTest.clickingTheHistoryTitleKeepsTheLabelAndFillSteady](../desktopTest/WorkHistoryFramesTest.kt) сравнивает пиксели шапки на Desktop в обеих темах. Повторить в начале, середине, конце ленты и при появлении прокрутки. Ручная прокрутка отменяет удержание. |
| **CHAT-06** Этапы и вызовы | Стрелка обычного вызова или этапа поворачивается за 120 мс, изменение высоты занимает 220 мс. Стрелка размышления синхронна раскрытию его текста. При закрытии этапа нижний край скрывает строки, итог остаётся виден. У отдельного вывода прозрачность меняется вместе с высотой. Превью рассуждения разворачивается в полный текст без дублирования. | Остановить анимацию повторным кликом в обе стороны. Уже видимые строки не должны мигать или перескакивать. При наведении на вызов за 120 мс освобождается место, за следующие 120 мс проявляются статус и стрелка. Ошибка видна постоянно. |

### Редактор, поток и вложения

| Требование | Поведение | Как проверить |
| --- | --- | --- |
| **CHAT-07** Выделение | Действия зависят от автора, области и возможностей чата. Меню реплики управляет всем сообщением. Правый клик по выводу предлагает действие для этого вызова. «Цитировать» относится к выделению. Протягивание по заголовку выделяет текст без переключения. Неподвижные повторные клики меняют направление раскрытия без выделения слова. Ссылка реагирует только в пределах символов. | Выделить текст в обе стороны, добавить фрагмент с Ctrl или ⌘, проверить копирование с разметкой. Навести на вложение и значок копирования. Подсказка появляется через 600 мс, галочка на 1 800 мс только после успешной записи. |
| **CHAT-08** Редактор и цитаты | Поле ввода работает как в AI Studio. Текст, живой Markdown, код и несколько цитат редактируются в одном документе. Цитата занимает свою строку, хранит фрагмент и доступную ссылку на источник. Ответ на реплику можно удалить независимо. | Вставить цитату в середину черновика. Продолжить ввод, удалить карточку, отменить удаление и отправить. Переход к цитате раскрывает нужный этап и выделяет источник. При его недоступности снимок текста сохраняется. |
| **CHAT-09** Потоковый текст | Чат использует отдельный компонент `AuroraStreamingText`. Поступающие части ответа сохраняют форматирование абзацев, выделения, ссылок, списков и кода. Новые данные не перезапускают появление уже видимого текста. | Разбить Markdown внутри разметки и составного символа. Проверить промежуточные состояния и итог. При чтении истории прокрутка остаётся на месте, при возврате в конец снова следует за потоком. |
| **CHAT-10** Диаграммы | Для Mermaid и PlantUML предусмотрен подключаемый `DiagramRenderer` через `ChatServices.diagrams`. Исходник остаётся частью сообщения и доступен для правки в редакторе. | Открыть один блок с рендерером, без него и с ошибкой. Сверить исходный текст после переключений. Долгая отрисовка не блокирует ввод. |
| **CHAT-11** Автодополнение | Набор источников, символы вызова, категории и действия настраиваются через `CompletionSource`. Поддерживаются вставка текста, ссылка, прикрепление файла и действие приложения. | Сменить запрос до получения первого ответа. Старые результаты не должны подменять новые. Проверить выбор мышью и с клавиатуры, пустой ответ, ошибку и закрытие по Escape. |
| **CHAT-12** Вложения | Нужен полный сценарий работы с файлами из AI Studio. По возможностям платформы поддерживаются выбор, вставка, перетаскивание, несколько файлов, отложенное чтение, просмотр, сохранение и действия с исходником. Изображения можно обрезать, поворачивать, размечать и сохранять отдельной копией. | Проверить ограничения размера и типа, подготовку, удаление одного файла, повтор при ошибке и отмену системного выбора. После правки сохранить копию с новым именем. Исходник, другие вложения и текст не должны измениться. |

### Оформление, состояние и приёмка

| Требование | Поведение | Как проверить |
| --- | --- | --- |
| **CHAT-13** Плавающие панели | Проект, название и субагенты занимают верхнюю строку. Выбор модели и контекст располагаются ниже. Панели и редактор находятся над туманом. При раскрытии этапа предыдущее сообщение под верхней панелью остаётся на месте без обрезания и вспышек фона. | На 320 и 1280 dp откройте проект, настройки движка и субагента. При прокрутке размытие не затрагивает подписи, фокус не добавляет рамку. |
| **CHAT-14** Палитры | В Aurora Classic преобладает зелёный. Лазуритовый и фиолетовый используются для дополнительных акцентов. В монохромной Aurora фон чата однотонный, без градиента и узора. Добавления и удаления в diff и сообщения об ошибках остаются цветными. | Сменить палитру и светлую или тёмную тему на открытом чате. Проверить цвет вставок, удалений и ошибок, подписи и сохранность черновика. После смены шрифта первый клик не сдвигает время и границу сообщения. |
| **CHAT-15** Запросы агента | Вопросы и разрешения входят в общую очередь. Вопросы объединяются в опросник, разрешения требуют отдельного явного решения. Неизвестный результат блокирует повтор до сверки с источником. | Открыть чат и ещё одно представление одного запроса, изменить ответ и отправить один раз. Проверить обязательные поля, частичную ошибку, срок действия и восстановление. Закрытие панели не должно означать согласие. |
| **CHAT-16** Состояние чата | Общая логика находится в `AgentChatState`. Отдельный экземпляр отвечает за конкретный чат. Данные передаются через `ChatSnapshot`, внешние действия через `onAction`. Приложение подключает движок, хранение и платформенные службы. Подтверждения относятся к конкретной попытке и ревизии. | Во время ответа подготовить следующий черновик. Проверить остановку, ошибку, повтор и запоздалую ревизию. Открыть субагента и вернуться с сохранением позиции и ввода. Изменённые настройки применяются после подтверждения. |
| **CHAT-17** Способы ввода | Tab и Shift+Tab переводят фокус. В поле появляется каретка. Enter отправляет текст или подтверждает подсказку, Shift+Enter добавляет строку. Enter и пробел переключают раскрытие. В меню стрелки и Home/End перемещают подсветку, Enter выполняет действие, Escape закрывает слой. | Проверить мышь, перо и касание. На телефоне удержание вызывает меню после отпускания, прокрутка отменяет жест. Клавиатурный фокус различим и возвращается к доступному элементу. При отключении движения сохраняются управление и смысл состояний. |
| **CHAT-18** Приёмка виджетов | Каждая страница раздела «Виджеты» содержит назначение, рабочий пример, анатомию, варианты, состояния, требования, способы ввода, доступность, размеры, отступы, токены, API с точными значениями по умолчанию и связи с другими страницами. | Переключить все поддерживаемые языки в открытых примерах на ширине 320 и 1280 dp. Проверить обе палитры и обе темы, читаемость и неизменную ширину селектора. Отдельно проверить промежуточные кадры и прерывания на живом интерфейсе. |
| **CHAT-19** Состав AI-chat | В «Компоненты → AI-chat» входят 15 основных компонентов — сообщение, его действия, цитата, закреплённый ответ, поле запроса, подсказки, вложение, запрос агента, выбор модели, ход работы, результат инструмента, код с diff, потоковый текст, список задач и индикатор работы. Ещё девять частей находятся в подгруппе «Элементы». «Агентский чат» остаётся в «Виджетах». Сборка использует общие реализации этих частей там, где они нужны. | Открыть каждую часть отдельно. Проверить взаимодействия, переходы и уменьшение движения, изменение свойств, копирование кода и сброс. Сопоставить с поведением в чате. На каждой странице есть спецификация, сценарии и проверяемые требования. |
| **CHAT-20** Пакеты и идентификаторы | Группа и каждая подгруппа образуют отдельные уровни папок и Kotlin-пакетов. Слова в именах пакетов разделяются знаком `_`. Примеры путей — `components/ai_chat/model_picker` и `components/text_fields/material_classic/material_text_field`. Внешние идентификаторы страниц не зависят от вложенности. | Убедиться, что `streaming-text` и `todo-list` доступны в AI-chat по прежним ID. Gradle находит все вложенные страницы, примеры, переводы, тесты и ресурсы. Поиск по имени группы возвращает все её компоненты. |
| **CHAT-21** Пошаговое меню параметров | Движок, модель и уровень рассуждения открывают соответствующие шаги одного выпадающего меню. В заголовке показаны шаг и предыдущий выбор. Выбор движка ведёт к его моделям, выбор модели — к доступным уровням. Выбор уровня отправляет конфигурацию сразу. Когда уровень не выбирается вручную, последний шаг содержит пояснение и явное действие «Применить». Закреплённые поля скрыты. | Открыть каждый доступный шаг напрямую. Проверить переходы назад, выбор другой модели, варианты без уровней, группировку по провайдеру и закреплённые параметры. На панели остаётся подтверждённая конфигурация, пока приложение не подтвердит новую. |
| **CHAT-22** Положение и управление меню | На компьютере высота панели при стандартной теме составляет 32 dp, строка меню — 40 dp, на сенсорном экране обе высоты — 48 dp. Интервал до меню — 4 dp, шапка от 56 dp. Меню учитывает границы окна, ограничено 480 dp по ширине и 420 dp по высоте. Доступны стрелки, Enter, «Назад», Escape и закрытие вне меню. | В начале, середине и конце выбора проверить возврат на предыдущий доступный шаг. Закрытие до применения отменяет изменения. После закрытия с клавиатуры фокус возвращается к исходной кнопке. Проверить загрузку, повтор после отказа и отсутствие пустого кадра при смене шага. |
| **CHAT-23** Отдельные элементы и состав | Подгруппа «Элементы» содержит девять самостоятельных строк и панелей — этап, вызов, вывод, Thinking, задача, подсказка, действие сообщения, вариант ответа и вариант модели. У каждого элемента есть публичный API, пример и спецификация. Составной компонент использует эту же реализацию и ведёт к ней из раздела «Состав». | Открыть «Ход работы», перейти по ссылкам к этапу, вызову, размышлению и выводу. Сверить состояние, текст и управление. В каталоге нет отсутствующих, повторных или циклических ссылок на составные части. |
| **CHAT-24** Ось и выравнивание | Линия доходит до конца раскрытого вывода. Заголовок занимает одну строку. Если текст не помещается, его конец плавно исчезает перед статусом и стрелкой. | Открыть последний результат и закрыть его повторным нажатием в середине движения. Сверить нижнюю точку линии. При ширине 320 dp проверить, что длинное название затухает без многоточия, а при наведении его начало остаётся на месте. В раскрытом результате проверить полное название. |
| **CHAT-25** Thinking | В ходе работы видны предоставленные источником текстовые пояснения агента. Для Thinking поток и готовый текст используют один заголовок. После завершения видны до двух строк. Заголовок и превью открывают полный текст с Markdown. Повторное нажатие плавно меняет направление. | Сверить положение значка и первой строки до и после завершения потока. Проверить выделение, код, таблицы и отказ рендерера. Каждый фрагмент должен быть доступен в истории один раз. В примере «Два размышления» промежуточный итог остаётся между двумя независимо раскрываемыми блоками. Финальный ответ остаётся вне истории. |
| **CHAT-26** Полный пример работы агента | В чате и отдельной истории доступен [AI mock](https://chatgpt.com/space/page_5a07e047a7908191ae4a4ccdb95122c6) про поиск по заметкам. Сценарий воспроизводит команды, ответы инструментов, три блока Thinking, работу двух субагентов, неудачные проверки, исправления и итог. Все команды и результаты заданы как локальные данные примера. | Запустить демонстрацию, сделать паузу, продолжить, изменить скорость, пройти по шагам и перейти к итогу. При повторе черновик сохраняется. Проверить, что результат появляется после своих событий и воспроизведение не запускает команды, запросы инструментов или запись файлов. |
| **CHAT-27** Условия выпуска | Каждый элемент сначала проверяется самостоятельно, затем в составе родителя и в рабочем виджете. Условиями приёмки служат читаемость, предсказуемое управление, устойчивые размеры и сохранность ввода. Общие компоненты наследуют тему и настройки Motion. Сетевые операции, хранение и подтверждения предоставляет приложение. | Проверить обычный и уменьшенный режимы движения, прерывания, повторные нажатия, Tab, Shift+Tab, мышь, касание и перо. Включить длинные переводы, смену чата, недоступность субагента и обрыв связи до подтверждения. Повтор не должен создавать дубликат решения. |
| **CHAT-28** Цитата внутри текста | `ChatReference` занимает одну позицию в общем поле ввода. Каретка встаёт слева и справа от цитаты. Стрелки проходят обе границы и соседние строки. Высота превью не создаёт лишних остановок. При выделении заливка текста и цитаты единая. Маркеры Markdown не появляются под движущейся границей, переносы строк сохраняются. Клик по тексту цитаты открывает источник с сохранением черновика. | Набрать текст с обеих сторон. Выделить весь черновик через Ctrl+A или ⌘A. Уменьшить и расширить выделение с Shift и каждой из четырёх стрелок. Начало остаётся на месте, каждый переход к следующей видимой позиции отражается на экране. Сверить тот же диапазон при быстром и медленном выделении мышью в обе стороны. Проверить Backspace, Delete, вырезание, отмену и повтор с двумя цитатами. Отмена восстанавливает ссылку. В буфер попадает разметка цитаты без служебного символа. |
| **CHAT-29** Границы действий | При наведении и нажатии заливка совпадает с областью действия и прилегает к краю составной строки. Скругления сохраняются. У вложения имя и значок открывают файл. Кнопки меню и удаления имеют свои области и не подсвечивают имя. | Навести указатель на первый пиксель у середины левого края `report.md`, нажать и отпустить. Проверить открытие, закрытие по Escape и удаление касанием. В покое, на промежуточных кадрах и после ухода нет полосы подложки, двойной рамки или сдвига текста. |
| **CHAT-30** Взаимодействие компонентов | У каждого компонента AI Chat отдельно и в составе виджета проверяют смену способов ввода. В меню выделена одна команда. Подсказка остаётся доступной при переводе указателя через зазор. Фокус с клавиатуры различим, нажатие не усиливает контур. | В обеих темах и палитрах проверить вход, нажатие, отпускание, уход, прерывание и сокращение движения. Перейти от мыши к стрелкам, Home, End, Tab и Shift+Tab. Проверить Enter, пробел, Escape, клик снаружи, касание и возврат фокуса. На Android системный возврат ведёт на предыдущий доступный шаг меню. |
| **CHAT-31** Слова и строки | Редактор обрабатывает клавиши по позициям текста. На Mac Option+← и Option+→ переходят по словам, ⌘+← и ⌘+→ — по видимым строкам. Для перемещения по словам на Windows и Linux используется Ctrl. Добавление Shift сохраняет начальную границу. Цитата проходит как один объект независимо от ширины и числа строк. При расширении выделения через цитату и обратном движении на одно слово обе границы и заливка восстанавливаются точно. У цитаты не остаётся выделенного пробела или перевода строки. | Поставить каретку перед цитатой, за которой идут два слова. Нажать Option+Shift+→ три раза. Сначала выделена цитата, затем она же и первое слово, затем оба слова. Повторить в обратном направлении, на двух соседних цитатах и в Markdown. Проверить Home, End, удаление слова и отмену. Выделить «Осталось проверить Android.» справа налево. Удерживая Option+Shift, нажать ← и →. Повторить зеркально слева от цитаты. Исходный диапазон и соседний текст должны сохраниться. |
| **CHAT-32** Мышь в редакторе | Ориентиром для работы с текстом служит [выделение в Word](https://support.microsoft.com/ru-ru/word/select-text). Двойной щелчок выделяет слово, тройной — исходный абзац. Shift продлевает диапазон от прежнего начала. Удержание за краем поля прокручивает текст. Переход к ссылке или изменение флажка не срабатывает при перетаскивании. При движении через цитату в любую сторону она выделяется целиком. На втором нажатии с удержанием диапазон расширяется по словам. С Shift сохраняется начальная позиция, даже если указатель проходит через неё. | Дважды щёлкнуть первую букву жирного слова, кода и подписи ссылки. Заменить и отменить. Трижды щёлкнуть текст до и после цитаты. Протянуть выделение за нижний край и обратно. Проверить клик по флажку, Ctrl или ⌘ с кликом по адресу и закрытие контекстного меню. Выполнить P01–P40 в обе стороны, сверить копию, замену и отмену для обычного и форматированного текста. |
| **CHAT-33** Команды Markdown | Команды оформления из меню и с клавиатуры применяются к одному диапазону. Оформление не меняет адреса цитат, вложения и исходник защищённых блоков. В спецификации «Редактора запроса» для каждого сценария указаны исходное состояние, действие и ожидаемый результат. | Сверить команды выделения, ввода, буфера, форматирования, отправки и мыши в самостоятельном редакторе и в чате. Проверить приоритет редактора над переключением панели по Ctrl+B или ⌘B, сохранение выделения при открытии меню, отмену одной командой и повтор. Отдельно проверить удержание Enter и ввод через IME. |
| **CHAT-34** Ответ и редактирование | Сверху внутри поля закреплено исходное сообщение. Слева видны цветная полоса, «В ответ» с именем автора и краткий текст, справа — крестик. Вложения и длинный черновик прокручиваются ниже. При правке показывается исходная версия. Если это ответ, сохраняется адресат, а действие отмены правки доступно отдельно. | Ответить, отправить и открыть сообщение для правки. Проверить переход к адресату и исходной версии, закрытие в обоих порядках, возврат фокуса и сохранение введённого текста, выделения, цитат и файлов. Повторить R01–R18 на узком экране. |
| **CHAT-35** Ответ внутри сообщения | После вложений и перед текстом отправленного ответа видна компактная строка с цветной полосой, фрагментом источника и знаком цитаты. Вся строка ведёт к исходной реплике. Если она вне экрана, чат плавно прокручивается к ней. Полностью видимое сообщение остаётся на месте. После остановки источник подсвечивается на 1,2 с, затем заливка гаснет за 300 мс. Ручная прокрутка и новый переход отменяют предыдущий. | В «Ответ в ленте» открыть источник мышью, касанием, Enter и пробелом. Выполнить R19–R34 на 320 и 1280 dp. Проверить работу с длинным текстом, вызовом инструмента, отсутствующим источником и новой репликой в пути. При уменьшенном движении пропускаются перемещение и затухание, пауза чтения сохраняется. |
| **CHAT-36** Внешнее состояние | Внутри одного диалога пришедший фрагмент ответа и подтверждение предыдущей правки не заменяют новое выделение, композицию IME или историю отмены. Смена `chatId` отделяет черновик, меню, запросы и позицию чтения. | Введите два фрагмента. Между ними передайте старое подтверждение и новый текст агента. Отмените вторую правку и переключите чат. Вернитесь к сохранённому черновику. |
| **CHAT-37** Возврат к чтению | Начальная позиция восстанавливается один раз без подсветки. При переходе по ссылке применяется проверенная версия. Повторное нажатие подсвечивает источник заново. При пополнении истории сохранённые раскрытия не должны смещать нажатую строку. | Подгрузите предыдущую страницу при прокрутке вверх. Сверьте положение сообщения и смещение. Повторите один переход дважды. Измените высоту редактора и сверните вызов во время потока. |
| **CHAT-38** Подтверждение изменений | До ответа приложения черновик сохраняет проверенные источники, текст и миниатюры. Обновление файла выполняется по исходному ID, отмена убирает только временную копию. Во время ожидания повторная отправка блокируется. | Запретите новый импорт, оставив в черновике файл. Измените его описание. Вызовите ошибку первого отправления и повторите ввод с клавиатуры. Сверьте текст и миниатюру на каждом кадре. |
| **CHAT-39** Результат HTML в потоке | Путь ссылки однозначно соответствует разрешённому файлу в текущем сообщении. Отдельную ссылку заменяет просмотрщик. В обычном абзаце видны и ссылка, и карточка под абзацем. Остальные файлы следуют в конце. | Передайте ссылку частями, повторите её в другом абзаце. Проверьте относительные пути, пробелы, одинаковые имена, переносы LF и CRLF. Измените высоту просмотра. Соседние строки остаются видны, каждый результат появляется один раз. |
| **CHAT-40** Открытие вложений | При клике на результат или изображение инструмента приложение может принять обработку. Если оно отказывается, открывается виджет просмотра. Редактирование черновика не зависит от этой настройки. | Покажите два сообщения с одинаковым ID файла. Откройте ссылку через приложение и снимок в чате. Проверьте ID источника, один просмотр на одно нажатие и возврат к исходной позиции. |
| **CHAT-41** Один ответ в разных экранах | Студия и мастер показывают один и тот же ход работы. Оба экрана задают набор `ChatSlots.expandedWork`. Во время работы видны действия строк вызовов. Наведение на них не открывает дополнительную кнопку всего ответа. Вступление, вызовы, размышления и промежуточные итоги относятся к одному `AgentMessage`. При завершении его `id` сохраняется. | Начать исполнение, получить два вызова, промежуточную фразу, размышление и итог. До завершения видна одна рабочая поверхность. После завершения итог остаётся один раз. Открыть историю и проверить порядок событий. |
| **CHAT-42** Палитра встраивания | В монохромной теме фон и парящие панели сплошные. Выделение, кнопки и обычные состояния нейтральны. У добавлений, удалений и ошибок сохранены смысловые цвета. | В открытом мастере переключить светлую и тёмную тему. Проверить вкладки, отдельное окно журнала и поле ответа. Открыть diff и ошибку. После выхода в студию настройки её палитры сохраняются. |

## Встраивание в приложение

Используйте модуль `ru.aequicor.aurora:ai-chat`. Приложение передаёт данные и выполняет действия. Один экземпляр виджета отвечает за текстовый документ, выделение, Undo/Redo, состояние меню, подгрузку видимых строк и анимацию. Для формы в существующем проекте начните со [скилла подключения](../../../../../skills/aurora-integration/SKILL.md).

```kotlin
@Composable
fun HostedAgentExample(
    snapshot: ChatSnapshot,
    onDraftChange: (ChatDraft) -> Unit,
    onAction: (ChatAction) -> Unit,
) {
    val state = rememberHostedAgentChatState(snapshot, onDraftChange)
    AuroraAgentChat(
        state = state,
        onAction = onAction,
        modifier = Modifier.fillMaxSize(),
        slots = ChatSlots(
            inputLabel = "Сообщение агенту",
            attachmentImporting = snapshot.draft.files.any { it.progress != null },
        ),
    )
}
```

### Снимок и редактирование

`rememberHostedAgentChatState(snapshot, onDraftChange)` связывает виджет с внешним хранилищем. Сообщения передаются в хронологическом порядке с уникальными ID. Каждая версия ответа содержит весь известный текст. Показывайте следующую версию с тем же ID. Принятый снимок обновляет экран без обратной отправки тех же данных. Виджет не создаёт временные сообщения с придуманными идентификаторами.

Перегрузка с `recordQuoteInsertion` добавляет подтверждённую вставку цитаты в историю целиком. Сначала приложение проверяет источник и его версию, затем применяет `ChatDraft.quoteAll(references)` к исходному диапазону. При передаче результата укажите `recordQuoteInsertion = true` только для принятой вставки. Shift, протягивание в обе стороны и выделение по словам проходят через объект целиком. После удаления и Undo должны вернуться тот же порядок ссылок, исходные ревизии и каретка. Парные маркеры в старом документе разделяются переносом строки с пересчётом обоих концов выделения. Текст из буфера обмена сам по себе не подтверждает источник.

`ChatAction.Send.content` содержит переданный черновик. Обрабатывайте его однократно. При `retainDraftOnSend` оставляйте редактор выключенным до подтверждения создания диалога. Отказ разблокирует ввод с прежним содержимым. После успешного создания показывайте отправленное сообщение из хранилища с исходной миниатюрой.

### Области экрана и доступность

- `top` заменяет шапку по умолчанию. `empty` заполняет пустой диалог. `messageFooter` размещает отчёты, варианты продолжения или отказанные ветки у соответствующего сообщения.
- `readOnly` скрывает ввод. `aboveComposer` остаётся видимым для запросов разрешения, согласования и остановки операции. У слота ограничена высота и есть собственная прокрутка. Вложенный ленивый список требует ограниченной высоты.
- `inputLabel` задаёт подсказку и доступное имя. `autoFocus` запрашивает каретку один раз при доступности ввода. `onAutoFocus` сообщает об успешной установке. После закрытия внешнего диалога измените `focusRequest` на новое ненулевое число. При обычном обновлении фокус не меняется. На телефоне не открывайте клавиатуру без намерения пользователя.
- `ChatCapabilities.inputEnabled` разрешает исправлять текст, а `sendEnabled` независимо разрешает отправку. `UserMessage.canEdit` ограничивает действие для конкретного сообщения. В журнале и при блокировке ввода действия, требующие редактирования, недоступны.

### История, инструменты и прокрутка

`ChatReadingAnchor(messageId, offsetPx)` использует индекс первого видимого сообщения и положительное смещение в пикселях от нижнего края обратного списка. `initialAnchor` применяется до первого сохранения позиции. После завершения ручной прокрутки `onReadingPosition` передаёт ID и смещение. Значение `(null, 0)` означает слежение за концом. `onLoadEarlier` вызывается у начала истории один раз для текущего старшего сообщения. `contentWidth` задаёт ширину чтения в пределах доступного места. `transcriptOverlay` получает список, фактические отступы и обработчик ручной прокрутки для полосы и ручек изменения ширины.

`expandedWork = null` оставляет раскрытия внутри виджета. При внешнем управлении задавайте набор `ChatWorkKey(messageId, stepId, eventId)`. ID могут содержать косые черты. Равенство проверяется отдельно для каждого уровня. Отсутствие ключа этапа возвращает автоматическое раскрытие текущего шага. Для события отсутствие ключа означает закрытое состояние. `onWorkExpanded` передаёт затронутый узел. `onAllWorkExpanded` меняет целую группу одной операцией. Применение снимка не повторяет нажатие. Во время роста ответа сохраняются ключи строк и текущая позиция. Между соседними этапами непрозрачная ось меняет длину вместе с раскрытием. При одновременном поступлении результата и следующего шага сначала становится читаемым результат.

`onOpenSource` передаёт ссылку приложению для проверки ревизии. После разрешения верните `navigateTo` и увеличьте `navigationSequence` для повторного перехода к тому же адресу. `onNavigated` завершает запрос, в том числе при отмене прокруткой. Отсутствующий источник не перенаправляется на соседнюю версию.

### Файлы и ссылки

- `onReply`, `onQuote`, `onEdit` передают намерения хосту. В отсутствие этих обработчиков сохраняется локальное поведение. `MessageReference.fragments` хранит последовательность `ReferenceFragment(text, format)`. `files` сохраняет метаданные и предпросмотр. `sourceRevision` служит непрозрачным ключом. Экспорт Markdown не содержит служебных ID, путей или бинарных данных.
- `attachmentEnabled` блокирует новый выбор, вставку, перенос и добавление из автодополнения. Существующие вложения сохраняются. `attachmentImporting` оставляет кнопку на месте во время импорта. `ChatFile.canEdit` отдельно запрещает правку неизменяемого снимка, сохраняя возможность удалить его из черновика.
- `onFilesAdded` передаёт список приложению до появления в черновике. `onFileEdited` получает исходный объект, изменённый объект и признак замены изображения. Изменение описания бинарного файла не требует считывания его содержимого. Замена изображения сохраняется атомарно, оригинал доступен при сбое. `onFileRemoved` получает ID при удалении.
- `tryOpenFile` передаёт приложению ID сообщения и файл. Верните `true`, если приложение само открыло файл. При `false` или отсутствии обработчика виджет открывает встроенный просмотр. Черновики по-прежнему открываются для редактирования. Задайте `ownerMessageId` в данных, если ID файлов повторяются. `displayInline` включает встроенный показ разрешённых HTML-результатов только при наличии `ChatServices.htmlPreview`. Приложение изолирует браузер и проверяет доступ. Без рендерера остаётся карточка файла.
- `ChatFileAccess.discard` освобождает временные копии при отмене локального импорта и удалении до отправки. Подтверждённый файл из истории остаётся доступным. Жизненным циклом файлов, добавленных через обработчики приложения, управляет приложение.

Для показа HTML нужны `displayInline = true`, HTML-тип или расширение и `ChatServices.htmlPreview`. Идентификатор сообщения ограничивает поиск файла. Поле `htmlSourceUri` служит только для сопоставления. Сопоставление убирает `file://` и `./`, приводит разделители к `/` и распознаёт `%20`. Полный путь должен совпасть точно. Для относительного пути допустимо единственное совпадение по конечным сегментам. Внутри кода, таблицы, незакрытой ссылки или при нескольких совпадениях встраивание по ссылке не выполняется. Приложение проверяет доступность содержимого при каждом показе. Без рендерера файл остаётся обычным вложением. Список `htmlSourceUri` не используется для загрузки внешних страниц.

Проверка размещения выполнена в [InlineResultsTest.kt](../commonTest/InlineResultsTest.kt) и [HostedInlineResultsTest.kt](../desktopTest/HostedInlineResultsTest.kt). Виджет измеряет результат в том же проходе, что текст. Копирование сохраняет исходную ссылку.

Реализация и проверки приведены в [HostedChat.kt](../commonMain/HostedChat.kt), [HostedTranscript.kt](../commonMain/messages/HostedTranscript.kt), [HostedChatTest.kt](../commonTest/HostedChatTest.kt) и [HostedTranscriptTest.kt](../desktopTest/HostedTranscriptTest.kt).


### Непрерывность движения

В стандартном режиме «Ход работы» появляется над ответом. При открытии история занимает место по мере раскрытия, а предыдущие строки смещаются на измеренную высоту заголовка. Для обычного заголовка на компьютере это 32 dp. При закрытии порядок обратный. В начале, середине и конце ленты запрещены однокадровое исчезновение реплики, подмена её фона и потеря нажатой точки. После полного цикла без ручной прокрутки исходная геометрия и содержимое должны восстановиться.

Проверять геометрию, цвет и текст в одних и тех же сценах на одинаковой плотности. Для совпадающих состояний допуски составляют 1 физический пиксель по положению и размеру, 0,25 px по толщине штриха и 3 уровня на канал RGB у однородной заливки. К расхождениям при переключении темы относятся отложенный перенос строки и изменение ширины при следующем нажатии.

## Границы состояния

Один `AgentChatState` принадлежит одному `chatId`. Он хранит общий черновик, текущий ход, очередь запросов и подтверждённые настройки. Интерфейс получает `ChatSnapshot` и передаёт действия в `onAction`. Подтверждение связывается с попыткой. Для растущего ответа передают накопленную редакцию с возрастающим номером. Запоздалое событие не перезаписывает более новую версию.

Локальный выбор раскрытия, выделение и положение ленты принадлежат представлению. При возвращении от субагента восстанавливается родительский диалог. Сеть, подключение к модели, история проектов и чтение долговременного хранилища остаются у приложения. Песочница использует только локальные сценарии.

## Приёмочная последовательность

1. Откройте «Диалог». Сверьте расположение вопроса, ответа, отметок времени и панелей до наведения. Проверьте правый клик по выделенной части заголовка.
2. Задержите указатель над ответом, переведите его на кнопку и в меню. Откройте контекстное меню из текста, выберите пункт клавишами, затем повторите переход мышью.
3. Откройте «Ход работы», этап и результат. Нажмите тот же заголовок повторно в середине перехода. Сравните положение на каждом кадре. При ручной прокрутке управление остаётся у пользователя.
4. Повторите шаги на коротком диалоге, при возникновении прокрутки, в середине истории и на последнем ответе. В движении сверяйте текст с предыдущим кадром в координатах самой реплики. Учитывайте маску панели и закруглённые углы, через которые виден фон.
5. Переключите тему и размер окна. Проверьте первый клик после замены шрифта. Для мобильного варианта проверьте удержание, отмену при прокрутке, системную клавиатуру и возврат.
6. Откройте примеры «Черновик», «Вложения», «Диаграммы», «Потоковый текст», «Вопросы» и «Разрешение». Проверьте ошибку, отмену и повтор с сохранением черновика. Для восстановления между запусками нужен сохраняемый приложением снимок.

[Команды, эталоны и проверка измерителя](../visualTest/README.md)

## Как читать справочник

У методов состояния тип результата указан в заголовке. `null` как значение по умолчанию допускает пропуск параметра. Если в столбце «Обязателен» стоит «Да», значение нужно передать, даже когда тип допускает `null`. `ChatMessage` объединяет `UserMessage`, `AgentMessage` и `RequestRecord`. `ChatAction` и `CompletionAction` описывают внешние действия и выбор подсказок. Источник предоставляет все данные, включая допустимость повтора, файлы и разрешения.

## Публичный API

### Значения перечислений

`Delivery` — `Sending`, `Delivered`, `Failed`. [ChatModel.kt, строка 25](../commonMain/ChatModel.kt#L25).

`ReplyStatus` — `Running`, `Completed`, `Stopped`, `Failed`. [ChatModel.kt, строка 26](../commonMain/ChatModel.kt#L26).

`WorkStatus` — `Waiting`, `Running`, `Completed`, `Stopped`, `Failed`. [ChatModel.kt, строка 27](../commonMain/ChatModel.kt#L27).

`OutputKind` — `Text`, `Markdown`, `Code`, `Diff`. [ChatModel.kt, строка 28](../commonMain/ChatModel.kt#L28).

`ToolKind` — `Read`, `Edit`, `Delete`, `Move`, `Search`, `Execute`, `Think`, `Fetch`, `SwitchMode`, `Other`. [ChatModel.kt, строка 30](../commonMain/ChatModel.kt#L30). Свойство `ToolKind.acp` содержит строковый идентификатор протокола. Обратное преобразование выполняет `ToolKind.fromAcp(kind: String?): ToolKind`. Если значение отсутствует или неизвестно, метод возвращает `Other`. Все соответствия перечислены в [таблице действий](../../../components/ai_chat/tool_result/docs/Specification.md).

`ChatActivity` — `Idle`, `Sending`, `Running`, `Waiting`, `Stopping`. [ChatModel.kt, строка 38](../commonMain/ChatModel.kt#L38).

`MessagePart` — `Body`, `Interim`, `History`, `Step`, `Tool`, `Output`, `Attachment`, `Code`. [ChatDraft.kt, строка 13](../commonMain/ChatDraft.kt#L13).

`FileIssue` — `Name`, `Extension`, `Type`, `Size`, `MissingLink`. [ChatFiles.kt, строка 9](../commonMain/ChatFiles.kt#L9).

`RequestOutcome` — `Editing`, `Sending`, `Accepted`, `Rejected`, `Unknown`, `Closed`, `Expired`. [Requests.kt, строка 45](../commonMain/Requests.kt#L45).

### Встраивание

#### `@Composable fun AuroraAgentChat(state: AgentChatState, onAction: (ChatAction) -> Unit, modifier: Modifier, services: ChatServices, backdropColor: Color, header: ChatHeader?): Unit`

[AgentChat.kt, строка 42](../commonMain/AgentChat.kt#L42).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `state` | Один экземпляр на чат. В нём доступны данные и правила переходов. | `AgentChatState` | Да | — |
| `onAction` | Выполняет разовое действие и передаёт результат в состояние чата. | `(ChatAction) -> Unit` | Да | — |
| `modifier` | Задаёт размер, отступы и оформление компонента. | `Modifier` | Нет | `Modifier` |
| `services` | Источники подсказок, доступ к файлам, рендерер диаграмм и часы. Подключаются по необходимости. | `ChatServices` | Нет | `ChatServices()` |
| `backdropColor` | Однотонный фон чата. По умолчанию фон задаёт палитра Aurora. | `Color` | Нет | `Color.Unspecified` |
| `header` | Дополнительные данные и действия верхней панели. Выбор модели и список субагентов получают данные из состояния чата. | `ChatHeader?` | Нет | `null` |

#### Состояние из внешнего хранилища

[HostedChat.kt](../commonMain/HostedChat.kt) содержит две перегрузки `rememberHostedAgentChatState`. Приложение передаёт `snapshot: ChatSnapshot` и `onDraftChange: (ChatDraft) -> Unit`. У второй перегрузки перед обработчиком есть обязательный `recordQuoteInsertion: Boolean`. Установите его для подтверждённой вставки цитаты, чтобы операция вошла в историю отмены. Обе функции возвращают `AgentChatState` и сохраняют текущее состояние редактора, пока не меняется `chatId`. В версиях сообщений из приложения порядок хронологический.

Перегрузка [AuroraAgentChat](../commonMain/AgentChat.kt) с дополнительным обязательным параметром `slots: ChatSlots` сохраняет остальные параметры и их умолчания. Вызов без него эквивалентен передаче `ChatSlots()`.

#### [ChatReadingAnchor](../commonMain/HostedChat.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `messageId` | Постоянный ID сообщения в этом чате. | `String` | Да | — |
| `offsetPx` | Смещение в пикселях от нижнего края обратного списка. Отрицательное значение приводится к нулю. | `Int` | Нет | `0` |

#### [ChatWorkKey](../commonMain/HostedChat.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `messageId` | Постоянный ID сообщения в этом чате. | `String` | Да | — |
| `stepId` | ID этапа. При пустом значении ключ адресует сообщение целиком. | `String?` | Нет | `null` |
| `eventId` | ID события внутри этапа. Для него требуется `stepId`. | `String?` | Нет | `null` |

#### [ChatSlots](../commonMain/HostedChat.kt)

Для управления подробностями до завершения ответа передайте `ChatSlots(liveWorkActions = true)`. Наведите указатель на средний вызов и откройте меню у верхнего края сообщения. «Развернуть полностью» показывает результаты, «Свернуть полностью» закрывает их и оставляет текущий этап на экране. [WorkRowFrame](../commonMain/LazyTranscript.kt) объединяет наведение на строки одного ответа. [LiveActionsTest](../desktopTest/LiveActionsTest.kt) проверяет положение меню и оба действия на Desktop.

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `readOnly` | Оставляет журнал, запросы и вложения. Скрывает редактор и недоступные операции. | `Boolean` | Нет | `false` |
| `inputLabel` | Доступное имя редактора. По умолчанию используется локализованное название поля. | `String?` | Нет | `null` |
| `autoFocus` | Запрашивает начальный фокус при первой готовности редактора. | `Boolean` | Нет | `false` |
| `focusRequest` | Новый ненулевой номер возвращает фокус в доступный редактор. Текст и выделение сохраняются. | `Long` | Нет | `0L` |
| `onAutoFocus` | Вызывается один раз после успешной стартовой установки фокуса. | `(() -> Unit)?` | Нет | `null` |
| `retainDraftOnSend` | Оставляет черновик и временные файлы до подтверждения отправки в следующем снимке приложения. | `Boolean` | Нет | `false` |
| `attachmentEnabled` | Разрешает добавлять файлы, если это допускает `ChatCapabilities`. | `Boolean` | Нет | `true` |
| `attachmentImporting` | Сообщает о незавершённом импорте. До завершения нельзя повторно изменять файлы. | `Boolean` | Нет | `false` |
| `contentWidth` | Максимальная ширина содержимого. Ограничивается фактической шириной контейнера. | `Dp?` | Нет | `null` |
| `transcriptOverlay` | Размещает полосу прокрутки или ручки поверх ленты. Получает её состояние, актуальные отступы и обработчик ручной прокрутки. | `(@Composable BoxScope.(LazyListState, PaddingValues, () -> Unit) -> Unit)?` | Нет | `null` |
| `top` | Заменяет штатную верхнюю панель чата. | `(@Composable () -> Unit)?` | Нет | `null` |
| `aboveComposer` | Панель над редактором, доступна также в журнале. | `(@Composable () -> Unit)?` | Нет | `null` |
| `empty` | Содержимое ленты, пока в ней нет сообщений. | `(@Composable () -> Unit)?` | Нет | `null` |
| `messageFooter` | Действия или отчёт под конкретным сообщением. Состояние привязывается к ID сообщения. | `(@Composable (ChatMessage) -> Unit)?` | Нет | `null` |
| `initialAnchor` | Однократное восстановление позиции без подсветки. Явный переход к источнику имеет приоритет. | `ChatReadingAnchor?` | Нет | `null` |
| `onReadingPosition` | После прокрутки сообщает ID и смещение. Пара `(null, 0)` означает слежение за концом ленты. | `((messageId: String?, offsetPx: Int) -> Unit)?` | Нет | `null` |
| `onLoadEarlier` | При достижении начала запрашивает предыдущую страницу один раз на текущий старший ID. | `(() -> Unit)?` | Нет | `null` |
| `expandedWork` | Набор раскрытых блоков под управлением приложения. Без него раскрытие хранится в виджете. | `Set<ChatWorkKey>?` | Нет | `null` |
| `onAllWorkExpanded` | Раскрыть или закрыть все вложенные этапы указанного сообщения. | `((messageId: String, expanded: Boolean) -> Unit)?` | Нет | `null` |
| `onWorkExpanded` | Изменение состояния конкретного сообщения, этапа или события. | `((messageId: String, expanded: Boolean, stepId: String?, eventId: String?) -> Unit)?` | Нет | `null` |
| `onOpenSource` | Передаёт приложению ссылку для проверки ревизии и загрузки нужной части истории. | `((MessageReference) -> Unit)?` | Нет | `null` |
| `navigateTo` | Разрешённая цель перехода. Переход начнётся, когда сообщение появится в ленте. | `MessageReference?` | Нет | `null` |
| `navigationSequence` | Увеличьте номер, чтобы заново перейти по той же ссылке. | `Long` | Нет | `0L` |
| `onNavigated` | Сообщает о завершении или прерывании текущего перехода. Снимите одноразовую цель. | `(() -> Unit)?` | Нет | `null` |
| `onReply` | Передаёт ссылку для закрепления над редактором. Приложение возвращает обновлённый черновик. | `((MessageReference) -> Unit)?` | Нет | `null` |
| `onQuote` | Передаёт упорядоченные ссылки и предложенную вставку. После проверки приложение возвращает канонический черновик. | `((references: List<MessageReference>, draft: ChatDraft) -> Unit)?` | Нет | `null` |
| `onEdit` | Запрос редактирования отправленного сообщения вместе с сохранённым ответом и файлами. | `((UserMessage) -> Unit)?` | Нет | `null` |
| `onFilesAdded` | Передаёт список выбранных файлов на проверку, импорт и подтверждение в снимке. | `((List<ChatFile>) -> Unit)?` | Нет | `null` |
| `onFileRemoved` | Удалить из черновика вложение с данным ID, сохранив файлы отправленных сообщений. | `((String) -> Unit)?` | Нет | `null` |
| `onFileEdited` | Принимает исходный файл, результат и признак изменения самого изображения. | `((original: ChatFile, updated: ChatFile, imageChanged: Boolean) -> Unit)?` | Нет | `null` |
| `tryOpenFile` | Принять открытие отправленного файла или вернуть `false` для локального просмотра. Сначала используется `ownerMessageId` файла, затем ID сообщения. Пустой ID допустим у отдельного результата инструмента. | `((messageId: String?, file: ChatFile) -> Boolean)?` | Нет | `null` |
| `showDraftFileActions` | Показывает меню файла и кнопку удаления в черновике. При импорте обе остаются на месте и недоступны. В компактном виде удаление выполняется в диалоге файла. Переданный `onFileRemoved` также включает кнопку удаления. | `Boolean` | Нет | `false` |
| `liveWorkActions` | На Desktop при наведении на любую строку активного ответа показывает у верхнего края одно меню. Можно раскрыть или свернуть подробности вызовов. Текущий этап остаётся видимым. | `Boolean` | Нет | `false` |

#### [ChatHeader](../commonMain/AgentBar.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `project` | Имя проекта. Пустая строка скрывает папку. | `String?` | Нет | `null` |
| `title` | Текущее название диалога. | `String?` | Нет | `null` |
| `contextPercent` | Занятая доля контекста, ограниченная диапазоном 0–100. | `Int?` | Нет | `null` |
| `onRename` | Получает новое имя без крайних пробелов. Хост обновляет `title`. | `((String) -> Unit)?` | Нет | `null` |
| `engineSettings` | Дополнительные параметры меню для ID действующего движка. Без них и без режимов шестерёнка скрыта. | `(@Composable (String) -> Unit)?` | Нет | `null` |
| `mode` | Доступные режимы текущего движка. Фиксированный режим можно не передавать. | `ChatAgentMode?` | Нет | `null` |

#### [ChatAgentMode](../commonMain/AgentBar.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `engineId` | ID движка, которому принадлежат параметры | `String` | Да | — |
| `selected` | Подтверждённый ID режима или null до выбора | `String?` | Да | — |
| `choices` | ID и подписи в порядке показа | `Map<String, String>` | Да | — |
| `onSelect` | Запрашивает смену режима по ID. Без обработчика доступен только просмотр | `((String) -> Unit)?` | Нет | `null` |
| `pending` | ID отправленного режима на время ожидания | `String?` | Нет | `null` |
| `error` | Ошибка применения настройки | `String?` | Нет | `null` |
| `descriptions` | Пояснения для каждого ID | `Map<String, String>` | Нет | `emptyMap()` |

### Управление состоянием

#### `AgentChatState(initial: ChatSnapshot)`

Один объект на чат. Изменения публикуются через свойство `snapshot` с закрытым сеттером. [AgentChatState.kt, строка 15](../commonMain/AgentChatState.kt#L15).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `initial` | Исходное состояние чата. | `ChatSnapshot` | Да | — |

#### `AgentChatState(chatId: String)`

Один объект на чат. Изменения публикуются через свойство `snapshot` с закрытым сеттером. [AgentChatState.kt, строка 16](../commonMain/AgentChatState.kt#L16).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |

#### `AgentChatState.updatePresentation(messages: List<ChatMessage>, subagents: List<ChatSubagent>, requests: List<AgentRequest>, settings: ChatSettings?): Unit`

Обновляет подписи и метаданные. Порядок и идентификаторы сообщений, запросов и вопросов должны совпасть. История ввода сохраняется. [AgentChatState.kt, строка 27](../commonMain/AgentChatState.kt#L27).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `messages` | Реплики в том же порядке и с теми же ID. | `List<ChatMessage>` | Нет | `snapshot.messages` |
| `subagents` | Доступные дочерние диалоги. | `List<ChatSubagent>` | Нет | `snapshot.subagents` |
| `requests` | Запросы с сохранением ключей всех вопросов. | `List<AgentRequest>` | Нет | `snapshot.requests.pending` |
| `settings` | Набор параметров агента. | `ChatSettings?` | Нет | `snapshot.settings` |

#### `AgentChatState.editDraft(value: ChatDraft, record: Boolean): Unit`

Заменяет черновик. Историю получают изменения текста или цитат при включённой записи. [AgentChatState.kt, строка 40](../commonMain/AgentChatState.kt#L40).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `value` | Черновик с новой позицией каретки. | `ChatDraft` | Да | — |
| `record` | Сохранять редактирование в истории отмены. | `Boolean` | Нет | `true` |

#### `AgentChatState.undo(): Unit`

Возвращает предыдущее изменение текста или цитат, сохраняя актуальные вложения. [AgentChatState.kt, строка 45](../commonMain/AgentChatState.kt#L45).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| — | Аргументов нет | — | — | — |

#### `AgentChatState.redo(): Unit`

Повторяет отменённое изменение. Новый ввод сбрасывает ветвь повтора. [AgentChatState.kt, строка 46](../commonMain/AgentChatState.kt#L46).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| — | Аргументов нет | — | — | — |

#### `AgentChatState.addQuote(reference: MessageReference): Unit`

Вставляет карточку вместо выделения, если разрешено цитирование. [AgentChatState.kt, строка 48](../commonMain/AgentChatState.kt#L48).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `reference` | Снимок фрагмента и ссылка на источник. | `MessageReference` | Да | — |

#### `AgentChatState.attach(file: ChatFile): Unit`

Проверяет политику вложений и добавляет файл. Повторный ID обновляет существующий элемент. [AgentChatState.kt, строка 52](../commonMain/AgentChatState.kt#L52).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `file` | Связанное вложение. | `ChatFile` | Да | — |

#### `AgentChatState.removeFile(id: String): Unit`

Убирает файл из текущего черновика. [AgentChatState.kt, строка 61](../commonMain/AgentChatState.kt#L61).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Ключ удаляемого вложения. | `String` | Да | — |

#### `AgentChatState.editMessage(id: String): Unit`

Переносит доступную исходящую реплику в редактор. Не меняет историю на сервере. [AgentChatState.kt, строка 63](../commonMain/AgentChatState.kt#L63).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Ключ собственной реплики для загрузки в редактор. | `String` | Да | — |

#### `AgentChatState.send(time: String): ChatAction.Send?`

Проверяет черновик и доступность отправки. При успехе создаёт ход и возвращает действие отправки, иначе возвращает `null`. [AgentChatState.kt, строка 69](../commonMain/AgentChatState.kt#L69).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `time` | Готовая подпись времени. | `String` | Нет | `""` |

#### `AgentChatState.retryMessage(id: String): ChatAction.Send?`

Повторяет только разрешённую доставку без потери следующего черновика. [AgentChatState.kt, строка 85](../commonMain/AgentChatState.kt#L85).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Ключ недоставленного сообщения. | `String` | Да | — |

#### `AgentChatState.resume(id: String, retry: Boolean): ChatAction.Resume?`

Создаёт новую попытку продолжения или повтора доступного ответа. Возвращает `null`, когда действие недоступно. [AgentChatState.kt, строка 98](../commonMain/AgentChatState.kt#L98).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Ключ остановленного или неуспешного ответа. | `String` | Да | — |
| `retry` | Повторить ошибочную попытку вместо продолжения. | `Boolean` | Нет | `false` |

#### `AgentChatState.stop(): ChatAction.Stop?`

Однократно запрашивает остановку. Для завершения нужно подтверждение движка. [AgentChatState.kt, строка 113](../commonMain/AgentChatState.kt#L113).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| — | Аргументов нет | — | — | — |

#### `AgentChatState.stopFailed(attempt: ChatAttempt, error: String): Unit`

Снимает ожидание остановки у соответствующего хода и сохраняет причину ошибки. [AgentChatState.kt, строка 121](../commonMain/AgentChatState.kt#L121).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `error` | Причина сбоя. Отсутствует при успехе. | `String` | Да | — |

#### `AgentChatState.delivery(attempt: ChatAttempt, error: String?, retryAllowed: Boolean): Unit`

Подтверждает доставку или помечает отправку как неуспешную. [AgentChatState.kt, строка 126](../commonMain/AgentChatState.kt#L126).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `retryAllowed` | Источник разрешает ещё одну попытку. | `Boolean` | Нет | `false` |

#### `AgentChatState.receive(attempt: ChatAttempt, revision: Long, reply: AgentMessage): Unit`

Принимает новую накопленную редакцию активного ответа. Чужая попытка, другой ответ и старая ревизия игнорируются. [AgentChatState.kt, строка 143](../commonMain/AgentChatState.kt#L143).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `revision` | Возрастающий номер редакции внутри попытки. | `Long` | Да | — |
| `reply` | Последняя накопленная версия ответа. | `AgentMessage` | Да | — |

#### `AgentChatState.connection(error: String?): Unit`

Передаёт причину недоступности или подтверждает восстановление связи. [AgentChatState.kt, строка 166](../commonMain/AgentChatState.kt#L166).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `error` | Описание потери связи или `null` при восстановлении. | `String?` | Да | — |

#### `AgentChatState.capabilities(value: ChatCapabilities): Unit`

Обновляет доступность функций и правила отправки. [AgentChatState.kt, строка 170](../commonMain/AgentChatState.kt#L170).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `value` | Новая политика возможностей и лимитов. | `ChatCapabilities` | Да | — |

#### `AgentChatState.subagent(value: ChatSubagent): Unit`

Добавляет или обновляет субагента по идентификатору. [AgentChatState.kt, строка 174](../commonMain/AgentChatState.kt#L174).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `value` | Состояние связанного субагента. | `ChatSubagent` | Да | — |

#### `AgentChatState.configure(value: ChatConfiguration): ChatAction.ApplySettings?`

Проверяет выбор и создаёт запрос на применение. Опубликованное значение до подтверждения сохраняется. [AgentChatState.kt, строка 180](../commonMain/AgentChatState.kt#L180).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `value` | Предлагаемое сочетание движка, модели и уровня. | `ChatConfiguration` | Да | — |

#### `AgentChatState.settingsLoaded(settings: ChatSettings): Unit`

Передаёт доступный набор параметров и результат загрузки. [AgentChatState.kt, строка 192](../commonMain/AgentChatState.kt#L192).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `settings` | Набор параметров агента. | `ChatSettings` | Да | — |

#### `AgentChatState.settingsApplied(attempt: ChatAttempt, error: String?): Unit`

Подтверждает изменение настроек или сообщает об ошибке конкретной попытки. [AgentChatState.kt, строка 196](../commonMain/AgentChatState.kt#L196).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |

#### `AgentChatState.enqueue(request: AgentRequest): Unit`

Добавляет запрос в очередь чата с учётом уже закрытых и активных ключей. [AgentChatState.kt, строка 209](../commonMain/AgentChatState.kt#L209).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `request` | Связанный запрос. | `AgentRequest` | Да | — |

#### `AgentChatState.goTo(index: Int): Unit`

Перемещает пользователя между полями текущей группы. [AgentChatState.kt, строка 210](../commonMain/AgentChatState.kt#L210).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `index` | Индекс поля, начиная с нуля. | `Int` | Да | — |

#### `AgentChatState.choose(key: AnswerKey, choice: String): Unit`

Изменяет один ответ с учётом режима выбора и доступных вариантов. [AgentChatState.kt, строка 212](../commonMain/AgentChatState.kt#L212).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |
| `choice` | Выбранный вариант ответа. | `String` | Да | — |

#### `AgentChatState.answer(key: AnswerKey, text: String): Unit`

Обновляет свободный текст ответа для текущего поля. [AgentChatState.kt, строка 223](../commonMain/AgentChatState.kt#L223).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |
| `text` | Содержимое в исходном виде. | `String` | Да | — |

#### `AgentChatState.skip(key: AnswerKey): Unit`

Отмечает допустимый пропуск ответа. [AgentChatState.kt, строка 224](../commonMain/AgentChatState.kt#L224).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |

#### `AgentChatState.submit(decision: String?): ChatAction.Submit?`

Проверяет обязательные поля и формирует пакет ответов или отдельное решение по разрешению. [AgentChatState.kt, строка 226](../commonMain/AgentChatState.kt#L226).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `decision` | Идентификатор явного решения по разрешению. | `String?` | Нет | `null` |

#### `AgentChatState.receipt(attempt: ChatAttempt, results: Map<AnswerKey, AnswerResult>): Unit`

Сопоставляет квитанции с ответами отправленной попытки. Отсутствие подтверждения оставляет неизвестный исход. [AgentChatState.kt, строка 234](../commonMain/AgentChatState.kt#L234).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `results` | Результат для каждого отправленного поля. | `Map<AnswerKey, AnswerResult>` | Да | — |

#### `AgentChatState.resolve(key: AnswerKey, result: AnswerResult, confirmed: AnswerDraft?): Unit`

Сверяет результат отдельного ответа с данными источника. [AgentChatState.kt, строка 245](../commonMain/AgentChatState.kt#L245).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |
| `result` | Подтверждённый результат сверки. | `AnswerResult` | Да | — |
| `confirmed` | Если передан, восстановленный ответ источника. | `AnswerDraft?` | Нет | `null` |

#### `AgentChatState.confirmActive(key: RequestKey): Unit`

После восстановления подтверждает, что источник по-прежнему ожидает ответ. [AgentChatState.kt, строка 262](../commonMain/AgentChatState.kt#L262).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `RequestKey` | Да | — |

#### `AgentChatState.closeRequest(key: RequestKey, expired: Boolean, outcome: String?): Unit`

Закрывает запрос или отмечает истечение срока с учётом сообщения от источника. [AgentChatState.kt, строка 264](../commonMain/AgentChatState.kt#L264).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `RequestKey` | Да | — |
| `expired` | Срок запроса истёк. | `Boolean` | Нет | `false` |
| `outcome` | Текст итога от источника для истории. | `String?` | Нет | `null` |

### Модель ленты, действия и службы

#### `ChatCapabilities(attachments: Boolean, quotes: Boolean, reply: Boolean, edit: Boolean, attachmentOnly: Boolean, quoteOnly: Boolean, stop: Boolean, showTools: Boolean, showSubagents: Boolean, imageEditing: Boolean, allowDeferredReading: Boolean, inlineImageBytes: Long?, maxFileBytes: Long?, allowedMimeTypes: Set<String>, sendEnabled: Boolean, inputEnabled: Boolean)`

[ChatModel.kt, строка 8](../commonMain/ChatModel.kt#L8).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attachments` | Разрешает добавлять файлы. | `Boolean` | Нет | `true` |
| `quotes` | Разрешает вставлять выделенные фрагменты. | `Boolean` | Нет | `true` |
| `reply` | Доступность ответа на реплику. | `Boolean` | Нет | `true` |
| `edit` | Разрешает редактировать свою реплику. | `Boolean` | Нет | `true` |
| `attachmentOnly` | Разрешает отправить только файл. | `Boolean` | Нет | `true` |
| `quoteOnly` | Разрешает отправить только цитату. | `Boolean` | Нет | `true` |
| `stop` | Разрешает запросить остановку ответа. | `Boolean` | Нет | `true` |
| `showTools` | Показывает ход работы и результаты. | `Boolean` | Нет | `true` |
| `showSubagents` | Даёт перейти к связанному субагенту. | `Boolean` | Нет | `true` |
| `imageEditing` | Открывает редактор для доступных изображений. | `Boolean` | Нет | `true` |
| `allowDeferredReading` | Разрешает передать ссылку для чтения позже. | `Boolean` | Нет | `false` |
| `inlineImageBytes` | Порог размера для встроенного изображения в байтах. | `Long?` | Нет | `null` |
| `maxFileBytes` | Предельный размер файла в байтах. | `Long?` | Нет | `null` |
| `allowedMimeTypes` | Допустимые MIME-типы. Пустой набор не ограничивает тип. | `Set<String>` | Нет | `emptySet()` |
| `sendEnabled` | Разрешает отправку. При запрете черновик можно продолжать редактировать. | `Boolean` | Нет | `true` |
| `inputEnabled` | Разрешает ввод, выбор источников и действия с черновиком. | `Boolean` | Нет | `true` |

#### `ToolEvent(id: String, title: String, status: WorkStatus, kind: ToolKind, content: List<ToolContent>, subagentId: String?, detailLabel: String?)`

[ChatModel.kt, строка 40](../commonMain/ChatModel.kt#L40).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `title` | Видимая подпись. | `String` | Да | — |
| `status` | Текущее состояние. | `WorkStatus` | Да | — |
| `kind` | Тип действия ACP для значка и подписи. | `ToolKind` | Нет | `ToolKind.Other` |
| `content` | Упорядоченные блоки результата. Форматы могут чередоваться и повторяться. | `List<ToolContent>` | Нет | `emptyList()` |
| `subagentId` | Ключ связанного субагента. | `String?` | Нет | `null` |
| `detailLabel` | Подпись первого текстового результата без пути. Отделена от содержимого при копировании. | `String?` | Нет | `null` |

Для команды передайте блок `ToolContent.Console` с командой и её выводом. Если источник присылает только новые символы, вызовите [`console.appendOutput(delta)`](../commonMain/ToolContent.kt#L24). Метод возвращает обновлённый блок и использует готовые границы фрагментов, если вывод уже открывали. Пустая строка сохраняет текущий экземпляр. При замене вывода целиком создайте блок с полным текстом. В обоих случаях передайте в `AgentChatState.receive` весь обновлённый ответ с прежним идентификатором и большей ревизией.

Для поиска укажите запрос в `title`, а совпадения с путями и номерами строк в `ToolContent.Code`. Для загрузки из сети передайте известный адрес или название ресурса и исходные блоки ответа. Ссылки в Markdown и изображения могут идти в любом порядке.

Для `ToolKind.Think` передайте текст через `ToolContent.Text` или `ToolContent.Markdown`. До завершения видны последние две непустые строки, после завершения — первые две. При раскрытии доступен весь текст. Примеры и параметры всех блоков описаны в [статье о результате инструмента](../../../components/ai_chat/tool_result/docs/Specification.md).

#### `WorkStep(id: String, title: String, status: WorkStatus, events: List<ToolEvent>, summary: String?)`

[ChatModel.kt, строка 49](../commonMain/ChatModel.kt#L49).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `title` | Видимая подпись. | `String` | Да | — |
| `status` | Текущее состояние. | `WorkStatus` | Да | — |
| `events` | Вызовы инструментов текущего этапа. | `List<ToolEvent>` | Нет | `emptyList()` |
| `summary` | Итог, который остаётся после сворачивания событий. | `String?` | Нет | `null` |

#### `UserMessage(id: String, content: ChatDraft, time: String, delivery: Delivery, error: String?, retryAllowed: Boolean, promptId: String?, canEdit: Boolean)`

[ChatModel.kt, строка 64](../commonMain/ChatModel.kt#L64).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `content` | Текст, цитаты и вложения сообщения. | `ChatDraft` | Да | — |
| `time` | Готовая подпись времени. | `String` | Нет | `""` |
| `delivery` | Состояние доставки реплики. | `Delivery` | Нет | `Delivery.Delivered` |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `retryAllowed` | Источник разрешает ещё одну попытку. | `Boolean` | Нет | `false` |
| `promptId` | Связывает части хода с исходным запросом. | `String?` | Нет | `null` |
| `canEdit` | Разрешает правку именно этого сообщения, если экран также допускает правку. | `Boolean` | Нет | `true` |

#### `AgentMessage(id: String, text: String, time: String, files: List<ChatFile>, steps: List<WorkStep>, status: ReplyStatus, interim: String?, error: String?, canContinue: Boolean, retryAllowed: Boolean, promptId: String?)`

[ChatModel.kt, строка 77](../commonMain/ChatModel.kt#L77).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `text` | Содержимое в исходном виде. | `String` | Нет | `""` |
| `time` | Готовая подпись времени. | `String` | Нет | `""` |
| `files` | Вложения в порядке показа. | `List<ChatFile>` | Нет | `emptyList()` |
| `steps` | Результат группировки из `workMessage`. Соседние записи без промежуточного итога отображаются вместе. | `List<WorkStep>` | Нет | `emptyList()` |
| `status` | Текущее состояние. | `ReplyStatus` | Нет | `ReplyStatus.Completed` |
| `interim` | Отдельное вступление или поток без этапов. После завершения ответа доступен в «Ходе работы» даже при пустом `steps`. Размышления этапов передавайте как `ToolKind.Think`, итоги — как `WorkStep.summary`. | `String?` | Нет | `null` |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `canContinue` | Движок разрешает продолжение. | `Boolean` | Нет | `false` |
| `retryAllowed` | Источник разрешает ещё одну попытку. | `Boolean` | Нет | `false` |
| `promptId` | Связывает части хода с исходным запросом. | `String?` | Нет | `null` |

#### `RequestRecord(id: String, prompt: String, text: String, time: String, outcome: RequestOutcome)`

[ChatModel.kt, строка 91](../commonMain/ChatModel.kt#L91).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `prompt` | Формулировка вопроса. | `String` | Да | — |
| `text` | Содержимое в исходном виде. | `String` | Да | — |
| `time` | Готовая подпись времени. | `String` | Нет | `""` |
| `outcome` | Состояние обработки ответа. | `RequestOutcome` | Нет | `RequestOutcome.Accepted` |

#### `ChatSubagent(id: String, title: String, status: WorkStatus, history: List<ChatMessage>?, error: String?, output: String?)`

[ChatModel.kt, строка 101](../commonMain/ChatModel.kt#L101).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `title` | Видимая подпись. | `String` | Да | — |
| `status` | Текущее состояние. | `WorkStatus` | Да | — |
| `history` | Загруженная история субагента. | `List<ChatMessage>?` | Нет | `null` |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `output` | Результат без истории сообщений. | `String?` | Нет | `null` |

#### `ChatModel(id: String, label: String, reasoning: List<String>, provider: String?)`

[ChatModel.kt, строка 111](../commonMain/ChatModel.kt#L111).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `label` | Подпись для пользователя. | `String` | Да | — |
| `reasoning` | Уровни рассуждения, доступные модели. | `List<String>` | Нет | `emptyList()` |
| `provider` | Подпись поставщика для группировки моделей. При `null` название модели показывается самостоятельно. | `String?` | Нет | `null` |

#### `ChatEngine(id: String, label: String, models: List<ChatModel>)`

[ChatModel.kt, строка 112](../commonMain/ChatModel.kt#L112).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `label` | Подпись для пользователя. | `String` | Да | — |
| `models` | Модели выбранного движка. | `List<ChatModel>` | Да | — |

#### `ChatConfiguration(engine: String, model: String, reasoning: String?)`

[ChatModel.kt, строка 113](../commonMain/ChatModel.kt#L113).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `engine` | Ключ движка. | `String` | Да | — |
| `model` | Ключ модели. | `String` | Да | — |
| `reasoning` | Ключ выбранного уровня или `null`, если уровней нет. | `String?` | Нет | `null` |

#### `ChatSettings(applied: ChatConfiguration, engines: List<ChatEngine>, fixedEngine: Boolean, fixedModel: Boolean, fixedReasoning: Boolean, loading: Boolean, error: String?, pending: ChatConfiguration?, attempt: Long?)`

[ChatModel.kt, строка 114](../commonMain/ChatModel.kt#L114).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `applied` | Последний подтверждённый выбор. | `ChatConfiguration` | Да | — |
| `engines` | Движки и их модели. | `List<ChatEngine>` | Да | — |
| `fixedEngine` | Блокирует смену движка. | `Boolean` | Нет | `false` |
| `fixedModel` | Блокирует смену модели. | `Boolean` | Нет | `false` |
| `fixedReasoning` | Блокирует смену уровня рассуждения. | `Boolean` | Нет | `false` |
| `loading` | Идёт обновление справочника настроек. | `Boolean` | Нет | `false` |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `pending` | Параметры, ожидающие применения. | `ChatConfiguration?` | Нет | `null` |
| `attempt` | Номер запроса изменения настроек. | `Long?` | Нет | `null` |

#### `ChatSettings.allows(value: ChatConfiguration): Boolean`

Проверяет ограничения движка, модели и уровня рассуждения. [ChatModel.kt, строка 125](../commonMain/ChatModel.kt#L125).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `value` | Выбор для проверки по справочнику и блокировкам. | `ChatConfiguration` | Да | — |

#### `ChatAttempt(chatId: String, sequence: Long)`

[ChatModel.kt, строка 135](../commonMain/ChatModel.kt#L135).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `sequence` | Последовательный номер операции. | `Long` | Да | — |

#### `ChatTurn(attempt: ChatAttempt, userId: String?, replyId: String, sending: Boolean, stopping: Boolean, lastRevision: Long)`

[ChatModel.kt, строка 136](../commonMain/ChatModel.kt#L136).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `userId` | Ключ исходящей реплики, когда она есть. | `String?` | Да | — |
| `replyId` | Ключ ожидаемого ответа агента. | `String` | Да | — |
| `sending` | Отправка ожидает подтверждения. | `Boolean` | Нет | `false` |
| `stopping` | Остановка уже запрошена. | `Boolean` | Нет | `false` |
| `lastRevision` | Последний принятый номер редакции. | `Long` | Нет | `-1` |

#### `ChatSnapshot(chatId: String, messages: List<ChatMessage>, draft: ChatDraft, turn: ChatTurn?, requests: RequestQueue, subagents: List<ChatSubagent>, settings: ChatSettings?, capabilities: ChatCapabilities, disconnected: String?, nextSequence: Long, stopError: String?)`

[ChatModel.kt, строка 145](../commonMain/ChatModel.kt#L145).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ чата. | `String` | Да | — |
| `messages` | Реплики от старых к новым с уникальными ID. | `List<ChatMessage>` | Нет | `emptyList()` |
| `draft` | Текст, выделение, цитаты и файлы следующей отправки. | `ChatDraft` | Нет | `ChatDraft()` |
| `turn` | Активная попытка отправки или ответа. | `ChatTurn?` | Нет | `null` |
| `requests` | Очередь вопросов и разрешений. | `RequestQueue` | Нет | `RequestQueue()` |
| `subagents` | Связанные дочерние диалоги. | `List<ChatSubagent>` | Нет | `emptyList()` |
| `settings` | Действующие параметры и доступные варианты. null скрывает панель. | `ChatSettings?` | Нет | `null` |
| `capabilities` | Возможности чата с учётом ограничений движка и экрана. | `ChatCapabilities` | Нет | `ChatCapabilities()` |
| `disconnected` | Причина разрыва связи. null означает, что связь доступна. | `String?` | Нет | `null` |
| `nextSequence` | Счётчик следующей попытки. Восстанавливается вместе с чатом. | `Long` | Нет | `1` |
| `stopError` | Ошибка последнего запроса остановки. | `String?` | Нет | `null` |

#### `ChatAction.Send(turn: ChatTurn, content: ChatDraft)`

[ChatModel.kt, строка 172](../commonMain/ChatModel.kt#L172).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `turn` | Созданный ход с ключом попытки. | `ChatTurn` | Да | — |
| `content` | Текст, цитаты и вложения сообщения. | `ChatDraft` | Да | — |

#### `ChatAction.Stop(attempt: ChatAttempt)`

[ChatModel.kt, строка 173](../commonMain/ChatModel.kt#L173).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |

#### `ChatAction.Resume(turn: ChatTurn, previousId: String, retry: Boolean)`

[ChatModel.kt, строка 174](../commonMain/ChatModel.kt#L174).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `turn` | Созданный ход с ключом попытки. | `ChatTurn` | Да | — |
| `previousId` | Ключ ответа, с которого продолжается работа. | `String` | Да | — |
| `retry` | Повторить ошибочную попытку вместо продолжения. | `Boolean` | Да | — |

#### `ChatAction.Submit(attempt: ChatAttempt, answers: List<SubmittedAnswer>)`

[ChatModel.kt, строка 175](../commonMain/ChatModel.kt#L175).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `answers` | Отправляемые ответы. | `List<SubmittedAnswer>` | Да | — |

#### `ChatAction.CheckAnswer(chatId: String, key: AnswerKey)`

Запрос сверки после неизвестного результата. Новая попытка отправки не создаётся. [ChatModel.kt, строка 176](../commonMain/ChatModel.kt#L176).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |

#### `ChatAction.ApplySettings(attempt: ChatAttempt, selection: ChatConfiguration)`

[ChatModel.kt, строка 177](../commonMain/ChatModel.kt#L177).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt` | Да | — |
| `selection` | Запрошенные параметры агента. | `ChatConfiguration` | Да | — |

#### `ChatAction.LoadSettings(chatId: String)`

[ChatModel.kt, строка 178](../commonMain/ChatModel.kt#L178).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |

#### `ChatAction.OpenSubagent(chatId: String, id: String)`

[ChatModel.kt, строка 179](../commonMain/ChatModel.kt#L179).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `id` | Ключ дочерней сессии. | `String` | Да | — |

#### `ChatAction.Completion(chatId: String, item: CompletionItem)`

[ChatModel.kt, строка 180](../commonMain/ChatModel.kt#L180).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `item` | Выбранная подсказка. | `CompletionItem` | Да | — |

#### `ChatAction.RetryAttachment(chatId: String, file: ChatFile)`

[ChatModel.kt, строка 181](../commonMain/ChatModel.kt#L181).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `file` | Связанное вложение. | `ChatFile` | Да | — |

#### `ChatAction.OpenSource(chatId: String, id: String)`

Приложение получает идентификатор для поиска отсутствующей реплики. [ChatModel.kt, строка 182](../commonMain/ChatModel.kt#L182).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `id` | Ключ сообщения для внешнего поиска. | `String` | Да | — |

#### `ChatAction.OpenLink(url: String)`

Приложение решает, открывать ли выбранную ссылку. [ChatModel.kt, строка 183](../commonMain/ChatModel.kt#L183).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `url` | Адрес для проверки и открытия приложением. | `String` | Да | — |

#### `ChatAction.Reconnect(chatId: String)`

[ChatModel.kt, строка 184](../commonMain/ChatModel.kt#L184).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |

#### `suspend fun DiagramRenderer.render(language: String, source: String): ImageBitmap`

Преобразует исходник в изображение. Вызывается асинхронно. [ChatModel.kt, строка 189](../commonMain/ChatModel.kt#L189).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `language` | Язык диаграммы из заголовка блока. | `String` | Да | — |
| `source` | Текст схемы без ограждения блока кода. | `String` | Да | — |

#### `ChatServices(completions: List<CompletionSource>, diagrams: DiagramRenderer?, files: ChatFileAccess?, htmlPreview: (@Composable (file: ChatFile, modifier: Modifier) -> Unit)?, clock: () -> String)`

[ChatModel.kt, строка 193](../commonMain/ChatModel.kt#L193).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `completions` | Источники подсказок. Пустой список отключает автодополнение. | `List<CompletionSource>` | Нет | `emptyList()` |
| `diagrams` | Отрисовка схемы по языку и исходному тексту. | `DiagramRenderer?` | Нет | `null` |
| `files` | Выбор, чтение и сохранение через службы платформы. | `ChatFileAccess?` | Нет | `null` |
| `htmlPreview` | Встраиваемый просмотр HTML из приложения. | `(@Composable (file: ChatFile, modifier: Modifier) -> Unit)?` | Нет | `null` |
| `clock` | Возвращает готовую подпись времени отправки. | `() -> String` | Нет | `{ "" }` |

### Текст, ссылки и выделение

#### `MessageTarget(part: MessagePart, stepId: String?, eventId: String?, fileId: String?, range: TextRange?, blockStart: Int?, blockIndex: Int, offset: Int)`

[ChatDraft.kt, строка 15](../commonMain/ChatDraft.kt#L15).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `part` | Область исходного сообщения. | `MessagePart` | Нет | `MessagePart.Body` |
| `stepId` | Ключ этапа. | `String?` | Нет | `null` |
| `eventId` | Ключ вызова. | `String?` | Нет | `null` |
| `fileId` | Ключ вложения. | `String?` | Нет | `null` |
| `range` | Диапазон символов в соответствующем тексте. | `TextRange?` | Нет | `null` |
| `blockStart` | Начальная позиция блока исходника. | `Int?` | Нет | `null` |
| `blockIndex` | Индекс блока в результате инструмента. | `Int` | Нет | `0` |
| `offset` | Смещение фрагмента внутри блока. | `Int` | Нет | `0` |

#### `MessageReference(sourceId: String?, text: String, author: String?, target: MessageTarget, format: OutputKind, fragments: List<ReferenceFragment>, files: List<ChatFile>, sourceRevision: String?)`

[ChatDraft.kt, строка 26](../commonMain/ChatDraft.kt#L26).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `sourceId` | Ключ сообщения, если он доступен. | `String?` | Да | — |
| `text` | Содержимое в исходном виде. | `String` | Да | — |
| `author` | Подпись автора для карточки. | `String?` | Нет | `null` |
| `target` | Точная область перехода. | `MessageTarget` | Нет | `MessageTarget()` |
| `format` | Формат фрагмента для копирования. | `OutputKind` | Нет | `OutputKind.Markdown` |
| `fragments` | Фрагменты разного формата в исходном порядке. | `List<ReferenceFragment>` | Нет | `emptyList()` |
| `files` | Подписи и миниатюры файлов исходной версии. | `List<ChatFile>` | Нет | `emptyList()` |
| `sourceRevision` | Ключ исходной версии. В копируемый текст не попадает. | `String?` | Нет | `null` |

#### `ChatDraft(text: String, quotes: List<MessageReference>, files: List<ChatFile>, replyTo: MessageReference?, editingId: String?, selection: TextRange)`

[ChatDraft.kt, строка 45](../commonMain/ChatDraft.kt#L45).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `text` | Текст с одним маркером на каждую цитату. | `String` | Нет | `""` |
| `quotes` | Цитаты в порядке маркеров. | `List<MessageReference>` | Нет | `emptyList()` |
| `files` | Вложения текущего черновика. | `List<ChatFile>` | Нет | `emptyList()` |
| `replyTo` | Ссылка на сообщение, которому отвечают. | `MessageReference?` | Нет | `null` |
| `editingId` | ID редактируемой реплики или null для новой. | `String?` | Нет | `null` |
| `selection` | Выделение или позиция каретки в исходном тексте. | `TextRange` | Нет | `TextRange(text.length)` |

#### `ChatDraft.canSend(features: ChatCapabilities): Boolean`

Проверяет содержимое и ограничения, без проверки занятости чата. [ChatDraft.kt, строка 69](../commonMain/ChatDraft.kt#L69).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `features` | Действующие правила отправки. | `ChatCapabilities` | Да | — |

#### `ChatDraft.quote(reference: MessageReference): ChatDraft`

Возвращает новый черновик с карточкой на месте выделения. [ChatDraft.kt, строка 76](../commonMain/ChatDraft.kt#L76).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `reference` | Снимок фрагмента и ссылка на источник. | `MessageReference` | Да | — |

#### `ChatDraft.replace(range: TextRange, value: String): ChatDraft`

Заменяет фрагмент. Карточки удаляются целиком, а внешние символы-маркеры обезвреживаются. [ChatDraft.kt, строка 83](../commonMain/ChatDraft.kt#L83).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `range` | Диапазон в исходном тексте черновика. | `TextRange` | Да | — |
| `value` | Новый текст для указанного диапазона. | `String` | Да | — |

### Подсказки

#### `CompletionQuery(chatId: String, trigger: Char, term: String, range: TextRange)`

[Completions.kt, строка 6](../commonMain/Completions.kt#L6).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `chatId` | Устойчивый ключ диалога. | `String` | Да | — |
| `trigger` | Символ, начавший подсказку. | `Char` | Да | — |
| `term` | Введённый поисковый фрагмент. | `String` | Да | — |
| `range` | Границы заменяемого токена. | `TextRange` | Да | — |

#### `CompletionAction.Insert(text: String)`

[Completions.kt, строка 14](../commonMain/Completions.kt#L14).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `text` | Вставляемый текст вместо запроса. | `String` | Да | — |

#### `CompletionAction.Link(url: String)`

[Completions.kt, строка 15](../commonMain/Completions.kt#L15).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `url` | Адрес для проверки и открытия приложением. | `String` | Да | — |

#### `CompletionAction.Attach(file: ChatFile)`

[Completions.kt, строка 16](../commonMain/Completions.kt#L16).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `file` | Связанное вложение. | `ChatFile` | Да | — |

#### `CompletionAction.Custom(id: String, replacement: String)`

Передаёт прикладную команду в обработчик приложения. [Completions.kt, строка 18](../commonMain/Completions.kt#L18).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Идентификатор обработчика в приложении. | `String` | Да | — |
| `replacement` | Текст на месте активного токена. | `String` | Нет | `""` |

#### `CompletionItem(id: String, title: String, category: String, action: CompletionAction, detail: String?)`

[Completions.kt, строка 21](../commonMain/Completions.kt#L21).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `title` | Видимая подпись. | `String` | Да | — |
| `category` | Группа в списке подсказок. | `String` | Да | — |
| `action` | Действие при выборе подсказки. | `CompletionAction` | Да | — |
| `detail` | Вторичная подпись. | `String?` | Нет | `null` |

#### `CompletionSource(triggers: Set<Char>, search: suspend (CompletionQuery) -> List<CompletionItem>)`

[Completions.kt, строка 29](../commonMain/Completions.kt#L29).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `triggers` | Символы начала запроса, например @ и /. | `Set<Char>` | Да | — |
| `search` | Асинхронно возвращает варианты с категорией и действием. | `suspend (CompletionQuery) -> List<CompletionItem>` | Да | — |

### Работа с файлами

#### `ImageMark(x: Int, y: Int, name: String, description: String)`

[ChatFiles.kt, строка 7](../commonMain/ChatFiles.kt#L7).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `x` | Координата метки по горизонтали в изображении. | `Int` | Да | — |
| `y` | Координата метки по вертикали в изображении. | `Int` | Да | — |
| `name` | Отображаемое имя. | `String` | Да | — |
| `description` | Дополнительное описание. | `String` | Нет | `""` |

#### `ChatFile(id: String, name: String, mime: String, bytes: ByteArray?, size: Long?, description: String, preview: ImageBitmap?, originalUri: String?, deferred: Boolean, marks: List<ImageMark>, progress: Float?, error: String?, retryAllowed: Boolean, canLink: Boolean, ownerMessageId: String?, canEdit: Boolean, displayInline: Boolean, htmlSourceUri: String?)`

[ChatFiles.kt, строка 11](../commonMain/ChatFiles.kt#L11).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `name` | Имя с расширением. | `String` | Да | — |
| `mime` | Заявленный MIME-тип файла. | `String` | Да | — |
| `bytes` | Содержимое в памяти, когда оно уже загружено. | `ByteArray?` | Нет | `null` |
| `size` | Размер в байтах, если известен. | `Long?` | Нет | `bytes?.size?.toLong()` |
| `description` | Дополнительное описание. | `String` | Нет | `""` |
| `preview` | Изображение для предпросмотра. | `ImageBitmap?` | Нет | `null` |
| `originalUri` | Ссылка для обращения к оригиналу. | `String?` | Нет | `null` |
| `deferred` | Передать ссылку и отложить чтение. | `Boolean` | Нет | `false` |
| `marks` | Подписи и координаты меток на изображении. | `List<ImageMark>` | Нет | `emptyList()` |
| `progress` | Доля от 0 до 1. Отрицательное значение означает неизвестную длительность. | `Float?` | Нет | `null` |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `retryAllowed` | Источник разрешает ещё одну попытку. | `Boolean` | Нет | `false` |
| `canLink` | Возможно ли передать ссылку на источник. | `Boolean` | Нет | `originalUri != null` |
| `ownerMessageId` | Стабильный ID сообщения-владельца для файлов с повторяющимися ключами. | `String?` | Нет | `null` |
| `canEdit` | Разрешает изменение метаданных или изображения. Удаление из черновика независимо. | `Boolean` | Нет | `true` |
| `displayInline` | Разрешает показать проверенный HTML внутри ответа при наличии рендерера. | `Boolean` | Нет | `false` |
| `htmlSourceUri` | Разрешённый путь HTML-результата для привязки к абзацу. Виджет не читает этот адрес и не открывает браузер. | `String?` | Нет | `null` |

#### `ChatFile.requiresLink(caps: ChatCapabilities): Boolean`

Определяет, нужна ли передача по ссылке с отложенным чтением. [ChatFiles.kt, строка 35](../commonMain/ChatFiles.kt#L35).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `caps` | Ограничения файлов в этом чате. | `ChatCapabilities` | Да | — |

#### `ChatFile.issue(caps: ChatCapabilities): FileIssue?`

Возвращает причину отказа либо `null`, если проверка пройдена. [ChatFiles.kt, строка 38](../commonMain/ChatFiles.kt#L38).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `caps` | Ограничения файлов в этом чате. | `ChatCapabilities` | Да | — |

#### `ChatFile.mediaType(name: String): String`

Определяет MIME-тип по расширению имени. [ChatFiles.kt, строка 62](../commonMain/ChatFiles.kt#L62).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `name` | Имя файла с расширением. | `String` | Да | — |

#### `ChatFileAccess(pick: (suspend () -> List<ChatFile>)?, read: (suspend (ChatFile) -> ByteArray)?, save: (suspend (ChatFile) -> Unit)?, reveal: (suspend (ChatFile) -> Unit)?, copy: (suspend (ChatFile) -> Unit)?, open: (suspend (ChatFile) -> Unit)?, paste: (suspend () -> List<ChatFile>)?, dropTarget: (@Composable (onFiles: (List<ChatFile>) -> Unit) -> Modifier)?, discard: (suspend (ChatFile) -> Unit)?)`

[ChatFiles.kt, строка 76](../commonMain/ChatFiles.kt#L76).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `pick` | Открывает системный выбор файлов. | `(suspend () -> List<ChatFile>)?` | Нет | `null` |
| `read` | Загружает содержимое выбранного файла. | `(suspend (ChatFile) -> ByteArray)?` | Нет | `null` |
| `save` | Сохраняет файл или его копию. | `(suspend (ChatFile) -> Unit)?` | Нет | `null` |
| `reveal` | Показывает расположение исходника. | `(suspend (ChatFile) -> Unit)?` | Нет | `null` |
| `copy` | Копирует доступное вложение. | `(suspend (ChatFile) -> Unit)?` | Нет | `null` |
| `open` | Открывает файл средствами платформы. | `(suspend (ChatFile) -> Unit)?` | Нет | `null` |
| `paste` | Возвращает вложения из буфера обмена. | `(suspend () -> List<ChatFile>)?` | Нет | `null` |
| `dropTarget` | Подключает обработчик перетаскивания к поверхности. | `(@Composable (onFiles: (List<ChatFile>) -> Unit) -> Modifier)?` | Нет | `null` |
| `discard` | Освобождает неподтверждённую копию или удалённый до отправки временный файл. | `(suspend (ChatFile) -> Unit)?` | Нет | `null` |

#### `@Composable expect fun rememberChatFileAccess(): ChatFileAccess`

Возвращает доступные службы платформы в текущей композиции. Вызывать внутри Compose. [ChatFiles.kt, строка 89](../commonMain/ChatFiles.kt#L89).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| — | Аргументов нет | — | — | — |

### Запросы и разрешения

#### `RequestKey(source: String, id: String)`

[Requests.kt, строка 4](../commonMain/Requests.kt#L4).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `source` | Идентификатор источника запроса. | `String` | Да | — |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |

#### `AnswerKey(request: RequestKey, questionId: String)`

[Requests.kt, строка 5](../commonMain/Requests.kt#L5).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `request` | Ключ запроса с идентификатором источника. | `RequestKey` | Да | — |
| `questionId` | Ключ вопроса внутри запроса. | `String` | Да | — |

#### `ChatQuestion(id: String, prompt: String, options: List<String>, multiple: Boolean, freeText: Boolean, required: Boolean, description: String?)`

[Requests.kt, строка 7](../commonMain/Requests.kt#L7).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `id` | Устойчивый идентификатор в пределах владельца. | `String` | Да | — |
| `prompt` | Формулировка вопроса. | `String` | Да | — |
| `options` | Доступные варианты в порядке показа. | `List<String>` | Нет | `emptyList()` |
| `multiple` | Разрешает отметить несколько вариантов. | `Boolean` | Нет | `false` |
| `freeText` | Разрешает свободный ввод. | `Boolean` | Нет | `options.isEmpty()` |
| `required` | Требуется ответ для отправки группы. | `Boolean` | Нет | `true` |
| `description` | Дополнительное описание. | `String?` | Нет | `null` |

#### `PermissionDetails(action: String, target: String?, arguments: String?, scope: String?, decisions: Map<String, String>)`

[Requests.kt, строка 17](../commonMain/Requests.kt#L17).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `action` | Название операции, которую предлагает выполнить агент. | `String` | Да | — |
| `target` | Объект операции. | `String?` | Нет | `null` |
| `arguments` | Аргументы запрошенной операции. | `String?` | Нет | `null` |
| `scope` | Область разрешения. | `String?` | Нет | `null` |
| `decisions` | Коды возможных решений с подписями. | `Map<String, String>` | Да | — |

#### `AgentRequest(key: RequestKey, questions: List<ChatQuestion>, permission: PermissionDetails?, subagentId: String?)`

[Requests.kt, строка 26](../commonMain/Requests.kt#L26).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `RequestKey` | Да | — |
| `questions` | Вопросы одной группы. | `List<ChatQuestion>` | Нет | `emptyList()` |
| `permission` | Одиночный запрос разрешения вместо вопросов. | `PermissionDetails?` | Нет | `null` |
| `subagentId` | Ключ связанного субагента. | `String?` | Нет | `null` |

#### `RequestField(key: AnswerKey, question: ChatQuestion, request: AgentRequest)`

[Requests.kt, строка 43](../commonMain/Requests.kt#L43).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |
| `question` | Описание активного вопроса. | `ChatQuestion` | Да | — |
| `request` | Связанный запрос. | `AgentRequest` | Да | — |

#### `AnswerDraft(choices: Set<String>, text: String, skipped: Boolean, outcome: RequestOutcome, attempt: ChatAttempt?, error: String?, retryAllowed: Boolean)`

[Requests.kt, строка 47](../commonMain/Requests.kt#L47).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `choices` | Выбранные варианты. | `Set<String>` | Нет | `emptySet()` |
| `text` | Содержимое в исходном виде. | `String` | Нет | `""` |
| `skipped` | Пользователь явно пропустил поле. | `Boolean` | Нет | `false` |
| `outcome` | Состояние обработки ответа. | `RequestOutcome` | Нет | `RequestOutcome.Editing` |
| `attempt` | Маркер операции из соответствующего действия. | `ChatAttempt?` | Нет | `null` |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `retryAllowed` | Источник разрешает ещё одну попытку. | `Boolean` | Нет | `false` |

#### `SubmittedAnswer(key: AnswerKey, choices: Set<String>, text: String, skipped: Boolean, decision: String?)`

[Requests.kt, строка 62](../commonMain/Requests.kt#L62).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |
| `choices` | Выбранные варианты. | `Set<String>` | Да | — |
| `text` | Содержимое в исходном виде. | `String` | Да | — |
| `skipped` | Пользователь явно пропустил поле. | `Boolean` | Да | — |
| `decision` | Идентификатор явного решения по разрешению. | `String?` | Нет | `null` |

#### `AnswerResult(outcome: RequestOutcome, error: String?, retryAllowed: Boolean)`

[Requests.kt, строка 70](../commonMain/Requests.kt#L70).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `outcome` | Состояние обработки ответа. | `RequestOutcome` | Да | — |
| `error` | Причина сбоя. Отсутствует при успехе. | `String?` | Нет | `null` |
| `retryAllowed` | Источник разрешает ещё одну попытку. | `Boolean` | Нет | `false` |

#### `RequestQueue(pending: List<AgentRequest>, answers: Map<AnswerKey, AnswerDraft>, frozen: List<RequestKey>, step: Int, invalid: AnswerKey?, resolved: Set<RequestKey>, awaitingConfirmation: Set<RequestKey>)`

[Requests.kt, строка 82](../commonMain/Requests.kt#L82).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `pending` | Ожидающие запросы в порядке получения. | `List<AgentRequest>` | Нет | `emptyList()` |
| `answers` | Черновики и результаты по составному ключу. | `Map<AnswerKey, AnswerDraft>` | Нет | `emptyMap()` |
| `frozen` | Группа запросов, состав которой зафиксирован на время ответа. | `List<RequestKey>` | Нет | `emptyList()` |
| `step` | Текущий индекс поля. | `Int` | Нет | `0` |
| `invalid` | Первое незаполненное обязательное поле. | `AnswerKey?` | Нет | `null` |
| `resolved` | Завершённые ключи запросов. | `Set<RequestKey>` | Нет | `emptySet()` |
| `awaitingConfirmation` | Восстановленные запросы, для которых нужно подтверждение источника. | `Set<RequestKey>` | Нет | `emptySet()` |

#### `RequestQueue.answer(key: AnswerKey): AnswerDraft`

Возвращает значение по ключу или пустой черновик. [Requests.kt, строка 103](../commonMain/Requests.kt#L103).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `key` | Ключ, по которому сопоставляются запрос и ответ. | `AnswerKey` | Да | — |

#### `RequestQueue.restoring(): RequestQueue`

Подготавливает очередь к восстановлению и проверке активности источником. [Requests.kt, строка 203](../commonMain/Requests.kt#L203).

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| — | Аргументов нет | — | — | — |
