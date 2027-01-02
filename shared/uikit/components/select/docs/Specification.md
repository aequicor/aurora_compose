# Выпадающий список

[AuroraSelect](../commonMain/AuroraSelect.kt) показывает одно значение. Нажатие открывает список.

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.dropdown.AuroraSelect

@Composable
fun Sample() {
    var selected by remember { mutableStateOf<Int?>(0) }
    val options = listOf("PDF", "SVG", "PNG")
    AuroraSelect(options, selected, { selected = it }, "Формат")
}
```

## Проверка

Выбор закрывает меню и передаёт новый индекс. Откройте список и нажмите Esc. Фокус вернётся на поле без изменения значения. Если недоступны все строки, поле отключено.

Стрелки перемещают фокус, Enter выбирает, Esc закрывает. Доступны имя, выбранное состояние и признак блокировки.

На Desktop тест [`selectSkipAndCancel`](../desktopTest/SelectMenuTest.kt) проверяет пропуск заблокированной строки, выбор касанием и возврат фокуса после Esc.

## Параметры AuroraSelect

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `options` | `List<String>` | Обязателен | Подписи в порядке показа. |
| `selectedIndex` | `Int?` | Обязателен | Индекс с нуля или null без выбора. |
| `onSelect` | `(Int) -> Unit` | Обязателен | Получает новый индекс с нуля. |
| `placeholder` | `String` | Обязателен | Подсказка при отсутствии выбора и доступное имя. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `enabled` | `Boolean` | `true` | Разрешает действия пользователя. |
| `disabledIndices` | `Set<Int>` | `emptySet()` | Индексы недоступных вариантов. |
