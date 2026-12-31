package example.login

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

@Composable
internal fun DeviceNote() {
    var note by remember { mutableStateOf("") }
    AuroraTheme(ThemeMode.AuroraLight) {
        AuroraOutlinedTextField(note, { note = it }, "Имя устройства", Modifier.testTag("device-name"))
    }
}
