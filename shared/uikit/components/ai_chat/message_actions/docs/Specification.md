# Действия с сообщением

Используйте `AuroraMessageActions`, когда рядом с ответом нужна отдельная кнопка команд. Приложение определяет состав меню и результат выбора. Для кнопки, которая появляется при наведении на реплику, передайте те же команды в [AuroraChatMessage](../../chat_message/docs/Specification.md).

```kotlin
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.icons.AuroraIcons

@Composable
fun SaveReply() {
    var saved by remember { mutableStateOf(false) }
    val action = MessageAction(if (saved) "Убрать" else "Сохранить", AuroraIcons.Star, saved) {
        saved = !saved
    }
    Row {
        BasicText(if (saved) "Сохранено" else "Ответ")
        AuroraMessageActions(listOf(action))
    }
}
```

Откройте пример внутри `AuroraTheme`. Наведите указатель на кнопку или коснитесь её и выберите «Сохранить». Состояние изменяет обработчик примера. В следующий раз меню предлагает «Убрать». Базовый цвет этой команды задаёт `Aurora.colors.danger`. Когда его контраст с подложкой ниже 4,5 к 1, [dangerOn](../../../../../../uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/tokens/AuroraColors.kt) осветляет или затемняет оттенок. В покое и на подсвеченной строке контраст рассчитывается отдельно. Флаг `destructive` определяет только оформление. Подтверждение удаления при необходимости реализует приложение.

## Состав

[Пункт меню](../../items/message_action_item/docs/Specification.md) показывает подпись и значок одной команды. При перемещении стрелками заливка отмечает активный пункт.

## Отзыв последней команды

**ACT-01.** Запустите `RevokeReplyExample`.

```kotlin
@Composable
fun RevokeReplyExample() {
    var saved by remember { mutableStateOf(false) }
    val action = MessageAction(if (saved) "Убрать" else "Сохранить", AuroraIcons.Star, saved) {
        saved = !saved
    }
    Row {
        BasicText(if (saved) "Сохранено" else "Ответ")
        AuroraMessageActions(if (saved) emptyList() else listOf(action))
    }
}
```

После сохранения исчезнет активная кнопка. Зарезервированная область останется, поэтому соседние элементы сохранят место. Если права изменились при открытом меню, передайте пустой список, пока панель видна. У кнопки сразу исчезнет семантика действия. До конца закрытия панель рисует прежние подписи в прежней позиции. При восстановлении списка меню останется закрытым до нового действия. Это обеспечивают [ActionMenu](../commonMain/AuroraMessageActions.kt) и [ChatMenuState.finishExit](../../../../composer/agent-chat/commonMain/ChatControls.kt). При изменении числа пунктов, подписи, иконки или признака `destructive` меню с клавиатурной навигацией снова запрашивает фокус для первой строки. Зажмите «Сохранить» и до отпускания замените его командой «Удалить». Отпускание не запустит ни одну из команд. Если изменился только обработчик, видимая команда остаётся прежней и вызывает актуальный обработчик.

## Выбор и отмена

**ACT-02.** Запустите `ReplyCommandsExample`.

```kotlin
@Composable
fun ReplyCommandsExample() {
    var saved by remember { mutableStateOf(false) }
    Row {
        BasicText(if (saved) "Сохранено" else "Ответ")
        AuroraMessageActions(
            actions = listOf(
                MessageAction("Сохранить") { saved = true },
                MessageAction("Убрать", destructive = true) { saved = false },
            ),
            outgoing = true,
            title = "Действия с ответом",
        )
    }
}
```

[ActionMenu](../commonMain/AuroraMessageActions.kt) задаёт кнопке роль `Button` и имя из `title`. Передавайте непустую подпись с контекстом. Текст каждой команды служит её доступным именем, иконка декоративная.

- Перейдите на кнопку с помощью Tab или Shift+Tab. Enter, Enter цифровой клавиатуры и пробел открывают меню при отпускании на той же кнопке. Смена фокуса между нажатием и отпусканием отменяет открытие. При открытии нажатием на кнопку панель запрашивает фокус первой строки.
- Нажмите ↑ на первой строке или ↓ на последней. Переход циклический. Home и End перемещают фокус в начало и конец. Tab и Shift+Tab передаются системе фокуса Compose. Активную строку на компьютере показывает заливка, нажатие не усиливает контур.
- Оставьте указатель над «Сохранить» и нажмите End. Подсветка переходит к «Убрать». Сдвиньте указатель по первой строке. В меню, открытом нажатием, фокус и подсветка возвращаются к «Сохранить». Enter выполнит эту команду. Меню, открытое наведением на реплику, оставляет фокус у редактора. [ActionMenu](../commonMain/AuroraMessageActions.kt) передаёт [MessageActionRow](../../items/message_action_item/commonMain/AuroraMessageActionItem.kt) способ управления подсветкой.
- Нажмите Enter или пробел. Сначала устанавливается закрытое состояние, затем синхронно вызывается `choose`. Окончания анимации ждать не нужно. Нажатие на строку мышью или касание выбирает её тем же способом.
- Escape отменяет выбор и запрашивает возврат фокуса кнопке при обычном открытии. Нажатие за пределами меню закрывает панель без вызова команды. После выбора и внешнего нажатия обработчик не запрашивает фокус кнопки. Дальнейший маршрут определяется приложением и платформой.

## Размещение и ввод

При ширине окна 320 dp сравните пример с `outgoing = true` и без него. В режиме слева направо первый вариант совмещает правые края панели и круга, второй — левые. Для письма справа налево привязка зеркальна. [MessageMenuPosition.calculatePosition](../../../../composer/agent-chat/commonMain/ChatControls.kt) открывает панель вниз, если там достаточно места или места больше, чем сверху. Иначе панель открывается вверх. Позиция ограничена окном. В виджете дополнительно учитываются видимые границы чата, если меню помещается в них.

На компьютере круг диаметром 24 dp находится в области 32 × 32 dp. При сенсорном вводе размер области 48 × 48 dp. Ширина панели равна ширине самой длинной подписи плюс 48 dp, округляется вверх до кратного 4 dp и ограничена диапазоном 112–280 dp. Внутри панели отступ 4 dp. Минимальная высота пункта 32 dp на компьютере и 48 dp на сенсорном экране. Добавьте несколько длинных команд. Подписи переносятся, после 280 dp содержимое прокручивается. Из темы приходят шрифт `label`, формы `small` и `pill`, интервал `small` и цвета.

## Открытие при наведении

**ACT-03.** В примере `SaveReply` наведите мышь на кнопку [AuroraMessageActions](../commonMain/AuroraMessageActions.kt). Меню раскроется без нажатия и сохранит клавиатурный фокус на прежнем элементе. Переведите указатель на «Сохранить». Панель останется открытой до выбора команды или ухода с панели. Уход закрывает меню без вызова обработчика. На сенсорном экране коснитесь кнопки для открытия.

Самостоятельная кнопка видна постоянно, пока есть команды. В составе сообщения [MessageHoverArea](../../../../composer/agent-chat/commonMain/messages/MessageHoverArea.kt) допускает наведение на кнопку после показа. [retainMenuHover](../../../../motion/motion/commonMain/chat/ChatMotion.kt) оставляет 120 мс на переход к панели. После посещения панели уход с неё сразу запускает закрытие. В [полном чате](../../../../composer/agent-chat/docs/Specification.md) правый клик также открывает контекстное меню у указателя. Команды для него формирует [messageOptions](../../../../composer/agent-chat/commonMain/messages/MessageActions.kt).

### Длинное меню редактора

У меню [форматирования](../../../../composer/agent-chat/commonMain/Composer.kt) 19 команд. [Область прокрутки](../commonMain/ActionMenuViewport.kt) рассчитывает допустимое число целых однострочных пунктов по высоте текста, типу ввода и свободному месту. При обычной плотности и стандартном шрифте на компьютере высота составляет 328 dp. Десять строк высотой 32 dp занимают 320 dp. Сверху и снизу остаётся по 4 dp. Внутренние отступы остаются на месте при прокрутке. Когда текст крупный или переносится, все строки доступны прокруткой. Индикатор толщиной 2 dp находится в свободном краевом отступе, следует за прокруткой и не занимает место у кнопок. Для письма справа налево он переходит влево.

Откройте меню с выделением от конца слова к началу. Нажмите End, затем Home, прокрутите до конца колёсиком и нажмите Escape. На первом экране полностью видны пункты от «Полужирный» до «Цитата Markdown», на последнем — от «Цитата Markdown» до «Повторить правку». Положение панели, содержимое и направление выделения сохраняются. Проверки выполняют [EditorFormattingTest](../../../../composer/agent-chat/desktopTest/EditorFormattingTest.kt) и [тест в браузере](../../../../../../scripts/web-tests/chat-islands.mjs).

**Смена способа ввода на Android.** Выделите текст, затем откройте «Форматирование» касанием. Ввод с физической клавиатуры доступен с первого нажатия. End сразу показывает «Повторить правку», Home возвращает к «Полужирный». На тестовом устройстве со стандартным размером текста помещаются шесть полных сенсорных строк. Проведите пальцем до конца списка. Последний экран должен совпадать с результатом End. Нажмите Escape и напечатайте замену. Исходное выделение сохраняется до ввода, замена занимает его место. [Проверка клавиш и касаний на эмуляторе](../../../../../../scripts/android-tests/format_menu.py).

## Motion

[rememberMessageMenuMotion](../../../../motion/motion/commonMain/chat/MessageMenuMotion.kt) раскрывает панель из круга за 160 мс при стандартной теме. До измерения позиции панели первый кадр сохраняет круг. Прозрачность текста растёт на последней четверти прогресса. Повторное открытие меняет цель текущего перехода. Для контекстного меню виджета используется проявление за 220 мс. На сенсорном экране [popupTransition](../../../../motion/motion/commonMain/panel/Popup.kt) одновременно меняет размер, прозрачность и вертикальное смещение. Передайте `AuroraMotion(normal = Duration.ZERO)` в тему, чтобы переключать панель без анимации.

## Проверки

- [hoverOpensWithoutTakingFocusAndClosesOnExit](../desktopTest/MessageActionsComponentTest.kt) на Desktop в обеих темах проверяет раскрытие без клика, сохранение фокуса, переход к пункту, уход без выбора и один вызов команды при повторном открытии.
- [movingBetweenPointerAndKeysHighlightsOnlyTheActiveCommand](../desktopTest/MessageActionsComponentTest.kt) проверяет на Desktop фокус, заливку обеих строк и выбор по Enter после перемещения указателя. [interaction-actions.mjs](../../../../../../scripts/web-tests/interaction-actions.mjs) сравнивает заливку строк контекстного меню в браузере после стрелки, Home, End и наведения в обеих темах.
- На Desktop [replacingAPressedCommandCancelsTheGesture](../desktopTest/MessageActionsComponentTest.kt) проверяет замену команды под пальцем, отмену касания и повторный выбор. [losingFocusDuringActivationCancelsTheShortcut](../desktopTest/MessageActionsComponentTest.kt) проверяет отпускание пробела на другой кнопке и открытие с цифровой клавиатуры.
- [MessageActionsComponentTest.escapeCancelsAndArrowNavigationWraps](../desktopTest/MessageActionsComponentTest.kt) на Desktop проверяет доступное имя, отмену без вызова, повторное открытие с клавиатуры, циклический переход и один вызов последнего пункта при отключённой анимации.
- [revocationRemovesTheTriggerAndDoesNotReopen](../desktopTest/MessageActionsComponentTest.kt) использует синтетическое касание в тёмной теме и проверяет отзыв команды. Это тест Compose Desktop, без проверки на физическом сенсорном экране.
- [AutomaticMotionTest.revokingTheLastActionClosesTheMenuOnceWithoutReopeningIt](../../../../composer/agent-chat/desktopTest/AutomaticMotionTest.kt) проверяет в виджете также положение закрывающейся панели. [MessageHoverTest.keyboardNavigationLightsTheChosenRowAfterARightClick](../../../../composer/agent-chat/desktopTest/MessageHoverTest.kt) проверяет подсветку и результат выбора в контекстном меню.

## Параметры

### [AuroraMessageActions](../commonMain/AuroraMessageActions.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `actions` | `List<MessageAction>` | Да | — | Команды в порядке показа |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор кнопки |
| `outgoing` | `Boolean` | Нет | `false` | Привязка к стороне исходящей реплики |
| `title` | `String` | Нет | `AuroraStrings.ChatMore.text` | Доступное имя кнопки |

### [MessageAction](../commonMain/AuroraMessageActions.kt)

| Параметр | Kotlin | Обязателен | По умолчанию | Назначение |
|---|---|---|---|---|
| `text` | `String` | Да | — | Подпись команды |
| `icon` | `ImageVector?` | Нет | `null` | Необязательный значок перед текстом |
| `destructive` | `Boolean` | Нет | `false` | Выделяет опасную команду цветом |
| `choose` | `() -> Unit` | Да | — | Обработчик выбора после начала закрытия |
