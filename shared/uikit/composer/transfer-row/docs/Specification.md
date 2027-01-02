# Передача файла

Показывает передачу одного файла и доступные действия при сбое. [Реализация AuroraTransferRow](../commonMain/AuroraTransferRow.kt).

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.composer.AuroraTransferRow

@Composable
fun TransferRowSample() {
    var step by remember { mutableStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (step < 3) AuroraTransferRow("design.pdf", if (step == 2) 1f else .65f,
            onRemove = { step = 3 },
            error = if (step == 0) "Нет соединения" else null,
            onRetry = { step = 1 })
        if (step == 1) AuroraButton("Готово", { step = 2 })
        if (step >= 2) AuroraButton("Сбросить", { step = 0 })
    }
}
```

## Поведение

Пример имитирует передачу без доступа к файлам. После повтора видно 65%. Нажмите «Готово», чтобы увидеть завершение. Если одновременно заданы ошибка и прогресс, строка показывает ошибку. Удаление вызывает `onRemove`, а исключить элемент из очереди должно приложение.

TRANSFER-01. При ошибке нажмите «Повторить». Строка снова покажет прогресс. Удаление и передачу выполняет приложение.

Tab переводит фокус, Enter и пробел активируют кнопку. У каждой кнопки есть имя файла и действие.

На Desktop тест [`retryProgressCompletionRemoveAndRestore`](../desktopTest/TransferRowTest.kt) проверяет повтор, завершение, удаление и возврат к исходному состоянию.

## Параметры AuroraTransferRow

| Параметр | Тип | По умолчанию | Назначение |
| --- | --- | --- | --- |
| `fileName` | `String` | Обязателен | Имя файла для строки и кнопок. |
| `progress` | `Float?` | Обязателен | Доля от 0 до 1. Для неизвестного объёма передайте null. |
| `onRemove` | `() -> Unit` | Обязателен | Запрашивает удаление строки из очереди. |
| `modifier` | `Modifier` | `Modifier` | Размер и расположение. |
| `error` | `String?` | `null` | Сообщение об ошибке заменяет индикатор прогресса. |
| `onRetry` | `(() -> Unit)?` | `null` | Доступен только при ошибке. Если не задан, кнопка повтора скрыта. |
