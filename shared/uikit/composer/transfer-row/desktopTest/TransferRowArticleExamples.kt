package ru.aequicor.specimens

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
