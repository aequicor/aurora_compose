# AuroraRequestOption

Вариант ответа в анкете агента. Используйте эту строку внутри [родительского компонента](../../../agent_request/docs/Specification.md) или собственной области выбора.

## Основной сценарий

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption

@Composable
internal fun RequestOptionExample() {
    val label = "Кратко"
    var selected by remember { mutableStateOf(false) }
    AuroraRequestOption(label = label, selected = selected, onSelect = { selected = !selected }, multiple = false)
}
```

**ROP-01.** Начните с пустого выбора и нажмите «Кратко». Обработчик `onSelect` обновит `selected`, после чего появится галочка в зарезервированной области. Desktop-тест `itemDispatchesActivation` проверяет переход из невыбранного в выбранное состояние. [Тест](../desktopTest/RequestOptionTest.kt) Для одиночного выбора используйте радиогруппу и храните один выбранный вариант у вызывающей стороны. [Исходник](../commonMain/AuroraRequestOption.kt)

## Второй сценарий

```kotlin
@Composable
internal fun RequestOptionAlternativeExample() {
    val label = "Добавить ссылки"
    var selected by remember { mutableStateOf(true) }
    AuroraRequestOption(label = label, selected = selected, onSelect = { selected = !selected }, multiple = true)
}
```

**ROP-02.** Откройте пример «Добавить ссылки» с `multiple = true` и проверьте роль флажка в дереве доступности. Нажмите отмеченную строку повторно. Обработчик снимет выбор, а место галочки сохранится. Вспомогательная технология получает роль флажка и состояние «отмечен» или «не отмечен». При `enabled = false` строка сохраняет выбор и перестаёт принимать активацию. Desktop-тест [multipleChoiceExposesCheckedStateAndDoesNotActivateWhileDisabled](../desktopTest/RequestOptionTest.kt) проверяет состояние флажка, Enter, мышь и касание.

## Размеры и клавиатура

Строка занимает естественную ширину в ограничениях родителя. Подпись переносится, а отметка остаётся на уровне первой строки. Минимальная высота составляет 36 dp, на сенсорных экранах 48 dp. Цвет, отступы и текст наследуются из AuroraTheme. [Исходник](../commonMain/AuroraRequestOption.kt)

Наведите указатель на доступную строку. [hoverEffect](../../../../../effects/hover-effect/commonMain/HoverEffect.kt) меняет заливку. При нажатии [surfacePress](../../../../../motion/motion/commonMain/press/Press.kt) слегка сжимает поверхность и возвращает её при отпускании. Контур сохраняется во всех состояниях. Tab и Shift+Tab перемещают фокус, Enter и пробел активируют доступную строку. Desktop-тест [hoverUsesSurfaceTintAndLeavesSelectionToTheCaller](../desktopTest/RequestOptionTest.kt) проверяет заливку при входе и выходе указателя, активацию при отпускании и сохранение выбора до обновления родителем.

Метка круглой формы для одиночного выбора и квадратной формы для множественного выбора следует исходнику `AuroraRequestInputs.kt` из Heartbeat-v2. Строка использует палитру и скругления Aurora, а выбор отмечается заливкой и галочкой.

## API

### `AuroraRequestOption(label, selected, onSelect, modifier, multiple, enabled)`

| Параметр | Тип Kotlin | Обязательный | По умолчанию | Назначение |
| --- | --- | --- | --- | --- |
| `label` | `String` | Да | — | Отображаемый текст. |
| `selected` | `Boolean` | Да | — | Указывает текущий выбор. |
| `onSelect` | `() -> Unit` | Да | — | Действие при активации. |
| `modifier` | `Modifier` | Нет | `Modifier` | Модификатор строки. |
| `multiple` | `Boolean` | Нет | `false` | Роль флажка для множественного выбора. |
| `enabled` | `Boolean` | Нет | `true` | Разрешает активацию. |

[Объявление](../commonMain/AuroraRequestOption.kt)
