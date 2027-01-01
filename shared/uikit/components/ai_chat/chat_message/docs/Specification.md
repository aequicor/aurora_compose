# Сообщение чата

`AuroraChatMessage` показывает одну реплику с автором, временем и состоянием доставки. Компонент подходит для карточки последнего ответа и небольшой переписки. Для редактирования, цитирования выделения, истории инструментов и полноценного Markdown используйте [чат агента](../../../../composer/agent-chat/docs/Specification.md).

```kotlin
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun LatestReply() {
    AuroraChatMessage(AgentMessage("result", "Все тесты прошли.", "14:07"))
}
```

Поместите пример в `AuroraTheme`. На экране слева появится ответ со временем. Выделите часть текста мышью. По умолчанию доступно выделение, кнопки команд нет.

## Состав

- [Меню действий](../../message_actions/docs/Specification.md) доступно у реплики, если в `actions` есть хотя бы одна команда.
- [Ответ на сообщение](../../chat_reply/docs/Specification.md) показывает под вложениями компактную строку с источником.
- [Цитата](../../chat_reference/docs/Specification.md) располагается среди абзацев сообщения внутри виджета. У неё собственное выделение и раскрытие.

## Вопрос, ответ и доставка

Запустите `RetryMessageExample` вместо `LatestReply`. Пример имитирует результат повторной отправки локально.

```kotlin
@Composable
fun RetryMessageExample() {
    var failed by remember { mutableStateOf(true) }
    val delivery = if (failed) Delivery.Failed else Delivery.Delivered
    AuroraChatMessage(
        UserMessage("prompt", ChatDraft("Запусти тесты"), "14:06", delivery),
        actions = if (failed) listOf(MessageAction("Повторить") { failed = false }) else emptyList(),
    )
}
```

Вопрос выравнивается вправо. При `Failed` видны подпись и граница ошибки. Выберите «Повторить». В примере убираются ошибка и последняя команда. В приложении результат передаёт владелец состояния. Например, перед ответом сервера можно передать `Delivery.Sending` и увидеть подпись отправки. По умолчанию действует `Delivery.Delivered`. При переходе из `Sending` в `Delivered` [MessageAnswer](../commonMain/AuroraChatMessage.kt) плавно убирает место под подписью отправки. Правый край остаётся на месте. При отключении движения применяется конечный размер.

[Модель ChatMessage](../../../../composer/agent-chat/commonMain/ChatModel.kt) определяет остальные варианты. Смените у первого примера `status` на `ReplyStatus.Running`, `Stopped`, `Failed`, затем `Completed`. При генерации время скрыто, остановка и ошибка получают разные подписи, завершённый ответ снова показывает время. `RequestRecord` выводит вопрос, при `RequestOutcome.Expired` ещё и подпись об истечении срока. При `Accepted` дополнительной подписи нет. Другие значения (`Editing`, `Sending`, `Rejected`, `Unknown`, `Closed`) получают подпись о закрытии. Точные условия задают [MessageAnswer и RequestRecordSummary](../commonMain/AuroraChatMessage.kt).

[PlainMessage](../commonMain/AuroraChatMessage.kt) показывает имена вложений перед вопросом и после ответа. Поле `replyTo` показывает [цитату](../../chat_reference/docs/Specification.md) без обработчика перехода. Если ответ пуст, виден промежуточный текст или подпись текущей работы. Ошибка из поля `error` выводится под содержимым. Файлы здесь не открываются. Для интерактивных вложений передайте собственное содержимое.

## Свой ответ и время

**MSG-01.** Запустите `MessageReportExample` и уменьшите доступную ширину до 320 dp.

```kotlin
@Composable
fun MessageReportExample() {
    AuroraChatMessage(AgentMessage("report", "Пройдено 12 из 12", "14:07")) {
        BasicText("Отчёт · " + it.text)
    }
}
```

Слот получает модель и заменяет всё тело, включая вложения и подробное сообщение об ошибке. Несколько элементов внутри слота располагаются сверху вниз. Для горизонтальной группы оберните их в `Row`. Статус и время остаются снаружи. Время переходит под содержимое. Верните стандартное тело и передайте текст с длинной первой строкой и короткой последней. Когда последняя строка вмещает время с зазором 8 dp и совпадают базовые линии, время поднимается к тексту. Если места нет, текст оканчивается переводом строки, содержит разнонаправленное письмо на последней строке или после него идут файлы агента либо сообщение об ошибке, время остаётся внизу. Пустое время скрыто. Проверки выполняют [TextTail.inlineOrigin и TimestampLayout](../commonMain/MessageGeometry.kt).

[MessageRow](../commonMain/MessageGeometry.kt) занимает ширину родителя и центрирует полосу до 680 dp. Боковой резерв равен 16 dp при ширине до 480 dp и на сенсорном экране, иначе 24 dp. [MessageFrameRow и messageFace](../commonMain/AuroraChatMessage.kt) ограничивают ширину реплики на компьютере до 600 dp, вопроса с файлами до 520 dp. На сенсорном экране вопрос занимает до 520 dp, ответ до 632 dp. Форма берётся из `Aurora.shapes.large`, текст из `Aurora.typography.body`, время из `caption`. Тема задаёт цвета и интервалы.

## Как открыть действия

**MSG-02.** Верните пример с повтором отправки. Пока команда доступна, наведите мышь на сообщение. Перейдите с него на появившийся круг. Откроется [меню действий](../../message_actions/docs/Specification.md). Невидимая кнопка не запускает наведение. [MessageHoverArea](../../../../composer/agent-chat/commonMain/messages/MessageHoverArea.kt) отслеживает поверхность и переход к кнопке, не перехватывая начало выделения.

Tab и Shift+Tab перемещают фокус между доступными целями. Фокус клавиатуры сразу показывает кнопку. Enter, пробел и Shift+F10 открывают меню при фокусе в предусмотренной области. Escape внутри меню запрашивает фокус кнопки при обычном открытии. Выбор команды оставляет дальнейший фокус приложению. При пустом списке нет действия и клавиатурной цели. Вспомогательным технологиям передаются автор через описание состояния и имя кнопки. Собственный слот отвечает за доступность своих элементов.

На узком сенсорном экране, по умолчанию уже 784 dp, удерживайте сообщение и отпустите палец или перо. [messageHold](../../../../composer/agent-chat/commonMain/MessageBubble.kt) проверяет системный порог долгого нажатия, отменяет жест при прокрутке, выходе за границы или втором касании. На широком экране доступна отдельная кнопка. Правый клик по фрагменту и выделение сразу нескольких реплик обрабатывает только [MessageFrame виджета](../../../../composer/agent-chat/commonMain/MessageBubble.kt).

## MSG-03. Перейти к источнику ответа

Откройте [состояние «Ответ в ленте»](../../chat_reply/docs/Specification.md) и нажмите значок либо текст. Отдельная реплика вызывает обработчик. В этом примере приложение показывает источник до возврата кнопкой. В [агентском чате](../../../../composer/agent-chat/docs/Specification.md) списком и подсветкой управляет виджет.

```kotlin
@Composable
fun MessageSourceExample() {
    val source = MessageReference("status", "Тесты прошли.", "Агент")
    val answer = UserMessage("sent", ChatDraft("Добавь в отчёт", replyTo = source), "10:31")
    var showing by remember { mutableStateOf(false) }
    if (showing) {
        androidx.compose.foundation.layout.Column {
            AuroraChatMessage(AgentMessage("status", source.text, "10:30"))
            ru.aequicor.uikit.components.AuroraButton("К ответу", { showing = false })
        }
    } else {
        AuroraChatMessage(answer, onOpenReply = { showing = it.sourceId == source.sourceId })
    }
}
```

Замените последний вызов на `AuroraChatMessage(answer)`. Строка остаётся в сообщении, но без обработчика нажатие ничего не открывает. Переданный слот `content` заменяет всё стандартное тело, включая эту строку. [`PlainMessage`](../commonMain/AuroraChatMessage.kt) использует ту же [`AuroraMessageReply`](../../chat_reply/commonMain/AuroraMessageReply.kt), что и [`MessageContent`](../../../../composer/agent-chat/commonMain/MessageBubble.kt). В самом чате текст вопроса, его вложения и встроенные цитаты остаются самостоятельными целями. У Reply есть только одно действие перехода.

## MSG-04. Место для заголовка и меню

На компьютере проверьте вопрос из одной строки и вопрос с переносом. При стандартных настройках между вопросом и ответом остаётся 12 dp. Заголовок истории высотой 32 dp появляется слева над ответом. Если в этом месте текст или время, заголовок получает отдельную строку. Ширина ответа при наведении сохраняется.

Первый вопрос под панелью настроек начинается через 12 dp. Когда настройки занимают только левую часть, пустой строки над вопросом нет. Перед раскрытием учитывается фактическая ширина панели. Счётчик контекста и меню субагентов справа требуют места для подъёма первого вопроса. При клике на заголовок проверьте неподвижность его верхнего края, видимость текста и времени вопроса, затем закройте историю. Исходные координаты восстанавливаются.

В [проверке кадров](../../../../composer/agent-chat/desktopTest/WorkHistoryFramesTest.kt) проверяются короткая переписка, середина истории и нижняя граница ленты. Для проверки полной пары используйте [PairedMotionCaptureTest](../../../../composer/agent-chat/desktopTest/PairedMotionCaptureTest.kt).

## Motion

[messageBadge](../../../../motion/motion/commonMain/chat/ChatMotion.kt) ждёт 500 мс и проявляет кнопку за 220 мс при стандартной теме. Возврат во время затухания продолжает переход с текущей прозрачности. При `AuroraMotion(normal = Duration.ZERO)` задержка наведения сохраняется, проявление происходит сразу. [smoothContentSize](../../../../motion/motion/commonMain/resize/ContentResize.kt) использует пружину темы для изменения размера самостоятельного сообщения. В виджете [timestampMotion](../../../../motion/motion/commonMain/chat/TimestampMotion.kt) связывает перенос времени с раскрытием истории.

## Проверки

- На Desktop [multipleSlotChildrenAndFooterStayInOrder](../desktopTest/ChatMessageComponentTest.kt) проверяет порядок заголовка, абзаца и времени при ширине 320 dp. [addingAnErrorDoesNotReuseThePreviousTextWidth](../desktopTest/ChatMessageComponentTest.kt) проверяет расширение реплики и положение времени под новой ошибкой.
- На Desktop [ChatMessageComponentTest.senderAndTimeFollowTheParentSpacing](../desktopTest/ChatMessageComponentTest.kt) проверяет выравнивание при отступе 21 dp, отдельное время, скрытие времени при генерации и отсутствие пустого меню.
- [bodySlotKeepsTimeAndTheBadgeDispatchesItsAction](../desktopTest/ChatMessageComponentTest.kt) проверяет тёмную тему, сохранение времени в слоте, неподвижность сообщения при наведении и выполнение команды.
- Для интеграции с виджетом [MessageHoverTest.aShortBubbleDoesNotChaseThePointerAndItsTimeStaysInline](../../../../composer/agent-chat/desktopTest/MessageHoverTest.kt) проверяет время внутри последней строки на нескольких плотностях. [AutomaticMotionTest.reversingTheBadgeDoesNotReplayItsDelayOrFlash](../../../../composer/agent-chat/desktopTest/AutomaticMotionTest.kt) проверяет прерывание проявления. Сенсорный сценарий самостоятельного компонента здесь описан по обработчику, без утверждения о прогоне на устройстве.

- [`SentReplyJumpTest.standaloneReplyUsesOneActionAcrossThumbnailTextAndIcon`](../../chat_reply/desktopTest/SentReplyJumpTest.kt) на Desktop проверяет передачу ссылки через `onOpenReply`, одиночный вызов и вариант без обработчика.

## Параметры

### [`AuroraChatMessage(message, modifier, actions, content)`](../commonMain/AuroraChatMessage.kt)

[Объявление AuroraChatMessage](../commonMain/AuroraChatMessage.kt) принимает модель и список команд от приложения. При смене `message.id` состояние меню создаётся заново.

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `message` | `ChatMessage` | Да | — | Автор, текст, статус, время и вложения |
| `modifier` | `Modifier` | Нет | `Modifier` | Внешняя строка сообщения |
| `actions` | `List<MessageAction>` | Нет | `emptyList()` | Доступные [команды](../../message_actions/docs/Specification.md) |
| `content` | `(@Composable (ChatMessage) -> Unit)?` | Нет | `null` | Собственное тело вместо стандартного |

### [`AuroraChatMessage(message, onOpenReply, modifier, actions)`](../commonMain/AuroraChatMessage.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `message` | `ChatMessage` | Да | — | Ссылка хранится в `UserMessage.content.replyTo`. Если она отсутствует, строка не рисуется. |
| `onOpenReply` | `(MessageReference) -> Unit` | Да | — | После активации получает исходную ссылку. За показ источника отвечает приложение. |
| `modifier` | `Modifier` | Нет | `Modifier` | Внешняя строка сообщения. |
| `actions` | `List<MessageAction>` | Нет | `emptyList()` | Меню реплики. Набор команд не влияет на доступность перехода. |
