# Уведомление

Показывает сообщение рядом с действием, которое его вызвало. [Реализация AuroraAlert](../commonMain/AuroraAlert.kt).

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.selection.AuroraSwitch

@Composable
fun AlertBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var visible by remember { mutableStateOf(true) }
        AuroraAlert("Черновик сохранён", "На устройстве",
            tone = AuroraStatusTone.Success, visible = visible, onDismiss = { visible = false })
        if (!visible) AuroraButton("Показать снова", { visible = true })
    }
}
```

## Поведение

В примере закройте сообщение и нажмите «Показать снова». Обработчик `onDismiss` сообщает о запросе на закрытие. Приложение обновляет `visible`. Если пропустить обработчик, кнопки закрытия не будет. Пустое пояснение оставляет только заголовок.

Tab переводит фокус, Enter и пробел активируют кнопку. Предупреждения и ошибки объявляются сразу. Остальные сообщения ждут паузы.

На Desktop тест [`dismissRestoresFocusAndCanBeReversed`](../../progress/desktopTest/FeedbackControlsTest.kt) проверяет возврат фокуса в примере, повторное открытие и закрытие касанием.

## Выравнивание и раскадровка

Значок, блок текста и кнопка закрытия имеют общий вертикальный центр. При переносе описания или увеличении области касания меняется высота всей строки. На Desktop [проверка центров](../desktopTest/AlertAlignmentTest.kt) измеряет реальные границы обоих значков и текстового блока.

Нажмите «Анимация» и выберите «Открытие» или «Закрытие». Ползунок и миниатюры управляют одним живым примером. Плашка раскрывается перед появлением текста. При закрытии текст исчезает первым. Системное сокращение движения отключает переход в обычном примере. [Проверка проигрывателя](../desktopTest/AlertStoryboardTest.kt) сравнивает кадры при перемотке в обе стороны и проверяет паузу, продолжение и выход.

## Параметры AuroraAlert

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `label` | `String` | Обязателен | Подпись и доступное имя. |
| `message` | `String` | Обязателен | Пояснение под заголовком. Пустая строка скрывает его. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `tone` | `AuroraStatusTone` | `AuroraStatusTone.Info` | Тип сообщения. Info, Success, Warning или Error. |
| `visible` | `Boolean` | `true` | Управляет появлением и скрытием сообщения. |
| `onDismiss` | `(() -> Unit)?` | `null` | Передайте обработчик закрытия и измените в нём `visible`. Без обработчика кнопка скрыта. |
