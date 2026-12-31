package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.ai_chat.ModelWizard

@Composable
internal fun ChatSettingsPanel(ui: ChatUi, modifier: Modifier) {
    val state = ui.state
    val snapshot = state.snapshot
    val settings = snapshot.settings ?: return
    ModelWizard(
        settings = settings,
        onApply = { ui.emit(state.configure(it)) },
        onDismiss = {},
        onRetryLoad = { ui.emit(ChatAction.LoadSettings(state.chatId)) },
        modifier = modifier,
        idle = snapshot.idle && !ui.applyingMode,
        solid = true,
    )
}
