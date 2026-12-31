package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal fun SettingsChoices(
    title: String,
    options: List<Pair<String, String>>,
    current: String?,
    enabled: Boolean,
    pick: (String) -> Unit,
) {
    Text(title, color = Aurora.colors.textPrimary, style = Aurora.typography.label, fontWeight = FontWeight.SemiBold)
    if (options.isEmpty()) Text(S.ChatNoData.text, style = Aurora.typography.bodySmall, color = Aurora.colors.textTertiary)
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        for ((id, text) in options) {
            val chosen = current == id
            ChatButton(text, Modifier.testTag("chat-setting-$id").semantics {
                selected = chosen
                role = Role.RadioButton
            }, enabled, selected = chosen) { pick(id) }
        }
    }
}
