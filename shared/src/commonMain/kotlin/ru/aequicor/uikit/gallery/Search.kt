package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun Search(query: String, update: (String) -> Unit, hint: String, tag: String, modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    BasicTextField(
        value = query,
        onValueChange = update,
        modifier = modifier.fillMaxWidth().testTag(tag)
            .keyboardFocusRing(Aurora.shapes.medium)
            .semantics { contentDescription = hint },
        singleLine = true,
        textStyle = Aurora.typography.label.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { input ->
            Row(Modifier.background(colors.surfaceInset, Aurora.shapes.medium)
                .height(42.dp).padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(AuroraIcons.Search, null, Modifier.size(16.dp), colors.textSecondary)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(hint, color = colors.textTertiary, style = Aurora.typography.label, maxLines = 1)
                    input()
                }
                if (query.isNotEmpty()) AuroraIconButton(AuroraIcons.Close, Label("Очистить", "Clear").text, { update("") })
            }
        },
    )
}
