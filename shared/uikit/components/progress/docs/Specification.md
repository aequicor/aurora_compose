# Индикатор прогресса

Показывает ход операции с известным объёмом или без него. [Реализация AuroraProgress](../commonMain/AuroraProgress.kt).

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.selection.AuroraSwitch

@Composable
fun ProgressBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var percent by remember { mutableStateOf(25) }
        AuroraProgress("Загрузка", percent / 100f)
        AuroraButton("Далее", { percent = (percent + 25) % 125 })
    }
}
```

## Поведение

Если загрузка началась до получения размера файла, передайте `progress = null`. После получения размера передайте долю, например `0.65f`. Значения за пределами диапазона ограничиваются нулём и единицей. При `showPercentage = false` подпись остаётся на месте.

Пока объём неизвестен, движется короткий сегмент. При сокращении движения он остаётся в центре.

Отображает данные и не получает фокус. Диктор получает название и долю выполнения или признак ожидания.

На Desktop тест [`progressHasFiniteAndUnknownRanges`](../desktopTest/FeedbackControlsTest.kt) проверяет доступный диапазон, включая отрицательные значения, NaN и неизвестный объём.

## Параметры AuroraProgress

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Подпись и доступное имя. |
| `progress` | `Float?` | Обязателен | Доля от 0 до 1. Для неизвестного объёма передайте null. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `showPercentage` | `Boolean` | `true` | Показывает процент рядом с подписью. |
