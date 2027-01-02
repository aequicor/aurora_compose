# Выбор по страницам

[AuroraPagedChoice](../commonMain/AuroraPagedChoice.kt) позволяет выбрать один вариант в длинном списке. Выбор сохраняется между страницами.

```kotlin
import androidx.compose.runtime.*
import ru.aequicor.uikit.composer.AuroraPagedChoice

@Composable
fun FormatChoice() {
    var page by remember { mutableStateOf(1) }
    var selected by remember { mutableStateOf<Int?>(0) }
    AuroraPagedChoice("Формат", listOf("PDF", "SVG", "PNG", "WEBP", "JPEG", "TIFF"),
        selected, { selected = it }, page, { page = it }, pageSize = 3)
}
```

## Проверка

Выберите строку, перелистните и вернитесь. Отметка остаётся у той же строки. PAGED-01. При размере страницы 3 выберите JPEG на второй странице. Обработчик получит индекс 4. Пустому списку соответствует страница 1.

Tab входит в группу один раз. Стрелки меняют выбор, пропуская недоступные строки. Доступны имя, выбранное состояние и признак блокировки.

На Desktop тест [`globalIndexSurvivesPaging`](../desktopTest/PagedChoiceTest.kt) проверяет сохранение выбора при возврате на страницу.

## Параметры AuroraPagedChoice

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Заголовок и доступное имя списка. |
| `options` | `List<String>` | Обязателен | Подписи в порядке показа. |
| `selectedIndex` | `Int?` | Обязателен | Индекс с нуля или null без выбора. |
| `onSelect` | `(Int) -> Unit` | Обязателен | Получает новый индекс с нуля. |
| `page` | `Int` | Обязателен | Номер текущей страницы от единицы. |
| `onPageChange` | `(Int) -> Unit` | Обязателен | Получает номер целевой страницы. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `pageSize` | `Int` | `4` | Число строк на странице, минимум одна. |
| `enabled` | `Boolean` | `true` | Разрешает действия пользователя. |
