# Группа аватаров

Показывает участников в ряд и раскрывает полный список имён. [Реализация AuroraAvatarGroup](../commonMain/AuroraAvatarGroup.kt).

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.composer.AuroraAvatarGroup

@Composable
fun AvatarGroupSample() {
    var expanded by remember { mutableStateOf(false) }
    AuroraAvatarGroup("Участники",
        listOf("Mia Park", "Leo Rossi", "Aya Kim", "Sam Lee", "Alex Chen"),
        expanded, { expanded = it })
}
```

## Поведение

Нажмите «+2» и найдите Alex Chen. Кнопка «−» возвращает компактный вид. Когда число имён не превышает `limit`, счётчик скрыт. Передавайте новое значение из `onExpandedChange` обратно в `expanded`.

ROSTER-01. Наведите указатель на аватар, чтобы увидеть имя. Нажмите счётчик, чтобы открыть список. Минус сворачивает его.

Tab переводит фокус, Enter и пробел активируют кнопку. Диктор читает полное имя вместо инициалов.

На Desktop тест [`counterOpensWithKeyboardAndClosesWithTouch`](../desktopTest/AvatarGroupTest.kt) проверяет раскрытие с клавиатуры и сворачивание касанием.

## Параметры AuroraAvatarGroup

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Участники |
| `names` | `List<String>` | Обязателен | Имена в порядке показа. Пустой список не занимает места. |
| `expanded` | `Boolean` | Обязателен | Показывает список, когда есть скрытые участники. |
| `onExpandedChange` | `(Boolean) -> Unit` | Обязателен | Получает новое состояние раскрытия. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `limit` | `Int` | `3` | Сколько аватаров оставить в строке, минимум один. |
