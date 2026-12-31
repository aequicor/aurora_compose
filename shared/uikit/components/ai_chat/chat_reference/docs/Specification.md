# Цитата в чате

`AuroraChatReference` показывает фрагмент сообщения в ответе или черновике. Источником может быть реплика, шаг работы или вывод инструмента. Чтобы показать всю переписку с навигацией по фрагментам, используйте [чат агента](../../../../composer/agent-chat/docs/Specification.md).

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton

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

В самом чате [DocumentLayout](../../../../composer/agent-chat/commonMain/editor/DocumentField.kt) вычисляет выделение по пересечению с маркером цитаты. Удаление доступно в редакторе. Обработчик сверяет актуальность черновика, заменяет диапазон маркера пустой строкой и запрашивает фокус ввода. Если содержимое успело измениться, устаревшее действие не применяется. В отправленном сообщении кнопки удаления нет.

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
