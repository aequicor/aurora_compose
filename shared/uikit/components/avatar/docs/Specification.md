# Аватар

Представляет участника фотографией или инициалами. [Реализация AuroraAvatar](../commonMain/AuroraAvatar.kt).

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.selection.AuroraSwitch

@Composable
fun AvatarBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var large by remember { mutableStateOf(false) }
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            AuroraAvatar("Алиса Ким", size = if (large) 56.dp else 40.dp)
        }
        AuroraSwitch("Крупный", large, { large = it })
    }
}
```

## Поведение

Передайте готовый `Painter` в `image`, чтобы заполнить круг портретом. Пока изображение загружается или если оно недоступно, передавайте `null`. При смене размера отведите место под наибольший диаметр.

Без фото видны первые буквы первого и последнего слов. Без имени появляется значок.

Отображает данные и не получает фокус. Диктор читает полное имя вместо инициалов.

На Desktop тест [`resize`](../desktopTest/AvatarRecordingTest.kt) проверяет запись изменения диаметра с 40 до 56 dp в обеих темах.

## Параметры AuroraAvatar

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Подпись и доступное имя. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `image` | `Painter?` | `null` | Готовое изображение заполняет круг с обрезкой по центру. |
| `size` | `Dp` | `40.dp` | Диаметр по умолчанию 40 dp. Задайте положительное значение. |
