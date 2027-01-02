# Радиогруппа

[AuroraRadioGroup](../commonMain/AuroraRadioGroup.kt) позволяет сравнить варианты и выбрать один из них.

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.selection.AuroraRadioGroup

@Composable
fun Sample() {
    var selected by remember { mutableStateOf<Int?>(0) }
    val options = listOf("PDF", "SVG", "PNG")
    AuroraRadioGroup("Формат", options, selected, { selected = it })
}
```

## Проверка

Нажатие на строку передаёт индекс. Повторный выбор ничего не меняет. При передаче `disabledIndices = setOf(1)` стрелка вниз переводит выбор с PDF на PNG.

Tab входит в группу один раз. Стрелки меняют выбор, пропуская недоступные строки. Доступны имя, выбранное состояние и признак блокировки.

На Desktop тест [`keyboardAndPointer`](../desktopTest/RadioGroupTest.kt) проверяет перемещение фокуса стрелками, выход по Tab и возврат по Shift+Tab.

## Параметры AuroraRadioGroup

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Доступное имя группы. |
| `options` | `List<String>` | Обязателен | Подписи в порядке показа. |
| `selectedIndex` | `Int?` | Обязателен | Индекс с нуля или null без выбора. |
| `onSelect` | `(Int) -> Unit` | Обязателен | Получает новый индекс с нуля. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `enabled` | `Boolean` | `true` | Разрешает действия пользователя. |
| `disabledIndices` | `Set<Int>` | `emptySet()` | Индексы недоступных вариантов. |
