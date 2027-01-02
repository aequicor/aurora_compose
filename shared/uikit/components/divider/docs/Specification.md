# Разделитель

Разделяет соседние блоки тонкой горизонтальной линией. [Реализация AuroraDivider](../commonMain/AuroraDivider.kt).

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.selection.AuroraSwitch

@Composable
fun DividerBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var caption by remember { mutableStateOf(true) }
        AuroraDivider(if (caption) "Сегодня" else "")
        AuroraSwitch("Подпись", caption, { caption = it })
    }
}
```

## Поведение

Вызов `AuroraDivider()` рисует сплошную линию без подписи. Передайте `label`, чтобы разделить линию на равные отрезки. Подпись займёт до 70% ширины, длинный текст перенесётся.

Пунктир чередует штрихи 4 dp и пробелы 3 dp.

Отображает данные и не получает фокус. Без подписи линия декоративна. Диктор читает только текст.

На Desktop тест [`iconOnlyRetainsNamesAndLongCaptionsWrap`](../../progress/desktopTest/FeedbackControlsTest.kt) проверяет доступность длинной подписи на ширине 240 dp.

## Параметры AuroraDivider

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | `""` | Подпись и доступное имя. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `dashed` | `Boolean` | `false` | Пунктир чередует штрихи 4 dp и пробелы 3 dp. |
