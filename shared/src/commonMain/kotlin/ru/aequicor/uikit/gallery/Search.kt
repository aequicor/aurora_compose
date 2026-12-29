package ru.aequicor.uikit.gallery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.CompactButtonSize
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.AuroraTextInput
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun Search(query: String, update: (String) -> Unit, hint: String, tag: String, modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    AuroraTextInput(
        query, update, modifier = modifier.testTag(tag), label = hint, textStyle = Aurora.typography.label,
        filled = true, shape = Aurora.shapes.medium,
    ) { _, input ->
        Row(Modifier.height(42.dp).padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AuroraIcons.Search, null, Modifier.size(16.dp), colors.textSecondary)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text(hint, color = colors.textTertiary, style = Aurora.typography.label, maxLines = 1)
                // Only the hint can use the clear slot. The editor keeps its width from the first key.
                Box(Modifier.fillMaxWidth().padding(end = CompactButtonSize)) { input() }
                if (query.isNotEmpty()) {
                    AuroraIconButton(AuroraIcons.Close, AuroraStrings.Clear.text, { update("") },
                        modifier = Modifier.align(Alignment.CenterEnd))
                }
            }
        }
    }
}
