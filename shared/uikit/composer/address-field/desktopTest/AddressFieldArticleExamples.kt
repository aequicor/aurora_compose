package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.composer.AddressField

@Composable
fun AddressExample() {
    var url by remember { mutableStateOf("") }
    AddressField(url, { url = it }, "Адрес", "Очистить адрес", "Нужен адрес HTTPS")
}

@Composable
fun AddressPanelExample() {
    var url by remember { mutableStateOf("http://example.org") }
    AddressField(
        value = url,
        onValueChange = { url = it },
        label = "Сайт",
        clearLabel = "Убрать адрес",
        invalidLabel = "Начните с https:// и укажите имя сайта",
        modifier = Modifier.widthIn(max = 420.dp),
    )
}
