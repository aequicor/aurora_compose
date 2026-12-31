# AuroraMessageActionItem

Действие в меню сообщения. Используйте эту строку внутри [родительского компонента](../../../message_actions/docs/Specification.md) или собственной области выбора.

## Основной сценарий

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.items.AuroraMessageActionItem

@Composable
internal fun MessageActionItemExample() {
    val label = "Сохранить"
    var selected by remember { mutableStateOf(false) }
    AuroraMessageActionItem(action = MessageAction(label, destructive = selected, choose = { selected = !selected }), message = true)
}
```

**MAI-01.** Нажмите «Сохранить». Вызов `MessageAction.choose` переключает оформление примера. Чтобы выполнить другую команду, передайте `onChoose`. При клике мышью команда выполняется после отпускания кнопки внутри строки. Desktop-тест `itemDispatchesActivation` проверяет один вызов действия, а `iconlessActionActivatesOnReleaseAndUsesCurrentOverride` проверяет вызов актуального обработчика при отпускании и с клавиатуры. [Тесты](../desktopTest/MessageActionItemTest.kt) [Исходник](../commonMain/AuroraMessageActionItem.kt)

## Второй сценарий

```kotlin
@Composable
internal fun MessageActionItemAlternativeExample() {
    val label = "Удалить"
    AuroraMessageActionItem(action = MessageAction(label, destructive = true, choose = {}), message = true)
}
```

**MAI-02.** Проверьте пункт «Удалить» с `MessageAction.destructive = true`. Пункт остаётся кнопкой при отсутствии иконки. Перейдите к нему клавишей Tab и нажмите Enter или пробел. Текст и обычная иконка используют цвет ошибки `Aurora.colors.danger`. Если контраст ниже 4,5 к 1, [dangerOn](../../../../../../../uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/tokens/AuroraColors.kt) подбирает ближайший более светлый или тёмный оттенок с достаточным контрастом. [PaletteTest.fourPalettesExposeTheSameRolesWithReadableForegrounds](../../../../../../src/commonTest/kotlin/ru/aequicor/uikit/gallery/PaletteTest.kt) проверяет обычную и подсвеченную строки в обеих темах Classic и Monochrome. Меню управляет закрытием и передачей фокуса. [Тесты](../desktopTest/MessageActionItemTest.kt) [Меню сообщения](../../../message_actions/docs/Specification.md)

## Размеры и клавиатура

Подпись переносится в доступной ширине. Цвет, отступы и текст наследуются из `AuroraTheme`. Используйте `keyboardActive`, чтобы подсветить строку при навигации в родительском меню. Desktop-тест `compactRowReflectsKeyboardHighlightWithoutChangingHeight` проверяет смену заливки и сохранение высоты компактной строки в этом состоянии. [Тест](../desktopTest/MessageActionItemTest.kt) [Исходник](../commonMain/AuroraMessageActionItem.kt)

## API

### `AuroraMessageActionItem(action, modifier, message, keyboardActive, surface, onChoose)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `action` | `MessageAction` | Да | — | Подпись, иконка, стиль и операция. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор строки. |
| `message` | `Boolean` | Нет | `true` | Использовать строку меню сообщения. |
| `keyboardActive` | `Boolean` | Нет | `false` | Подсветить пункт при навигации в меню. |
| `surface` | `Color` | Нет | `Aurora.colors.chatBadge` | Цвет поверхности компактного меню. |
| `onChoose` | `() -> Unit` | Нет | `action.choose` | Действие при активации. |

[Объявление](../commonMain/AuroraMessageActionItem.kt)
