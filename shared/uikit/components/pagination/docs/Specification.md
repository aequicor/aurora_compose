# Пагинация

[AuroraPagination](../commonMain/AuroraPagination.kt) переключает страницы результатов. В узкой области показывает меньше номеров.

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.AuroraPagination

@Composable
fun Sample() {
    var page by remember { mutableStateOf(3) }
    AuroraPagination(page, 24, { page = it })
}
```

## Проверка

Многоточие сдвигает окно на пять страниц в пределах списка. Для короткого списка передайте `pageCount = 3`. На третьей странице кнопка перехода вперёд недоступна.

Tab перемещает фокус, Enter и пробел открывают страницу. Каждая кнопка сообщает назначение. Текущая страница отмечена как выбранная.

На Desktop тест [`jumpAndBoundaries`](../desktopTest/PaginationTest.kt) проверяет переход на пять страниц, выбор с клавиатуры и блокировку крайних стрелок.

## Параметры AuroraPagination

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `page` | `Int` | Обязателен | Номер текущей страницы от единицы. |
| `pageCount` | `Int` | Обязателен | Число страниц, минимум одна. |
| `onPageChange` | `(Int) -> Unit` | Обязателен | Получает номер целевой страницы. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `enabled` | `Boolean` | `true` | Разрешает действия пользователя. |
