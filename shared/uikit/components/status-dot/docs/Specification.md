# Индикатор статуса

Обозначает состояние сервиса или участника цветом и текстом. [Реализация AuroraStatusDot](../commonMain/AuroraStatusDot.kt).

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.selection.AuroraSwitch

@Composable
fun StatusDotBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var done by remember { mutableStateOf(true) }
        AuroraStatusDot(if (done) "Готово" else "Загрузка",
            if (done) AuroraStatusTone.Success else AuroraStatusTone.Info)
        AuroraSwitch("Готово", done, { done = it })
    }
}
```

## Поведение

Чтобы обозначить состояние рядом с текстом, передайте `showLabel = false` и осмысленную подпись. Без пояснения оставьте текст видимым. Цвет не должен быть единственным признаком состояния.

Скрывайте подпись только рядом с пояснением. Диктор прочитает её в обоих режимах.

Отображает данные и не получает фокус.

На Desktop тест [`iconOnlyRetainsNamesAndLongCaptionsWrap`](../../progress/desktopTest/FeedbackControlsTest.kt) проверяет доступное имя при скрытой подписи.

## Параметры AuroraStatusDot

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Подпись и доступное имя. |
| `tone` | `AuroraStatusTone` | Обязателен | Тип сообщения. Info, Success, Warning или Error. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `showLabel` | `Boolean` | `true` | Отображает текст справа от точки. |
