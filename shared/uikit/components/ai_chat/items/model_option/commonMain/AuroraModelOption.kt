package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.TranscriptIcons
import ru.aequicor.uikit.components.ai_chat.WizardButton
import ru.aequicor.uikit.components.ai_chat.WizardText
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraModelOption(
    name: String,
    selected: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accessibleLabel: String = name,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val touch = getPlatform().usesTouchLayout
    val chosen = selected
    val fill = if (selected) colors.chatPickerCurrent else Color.Transparent
    WizardButton(
        accessibleLabel, onChoose,
        modifier.fillMaxWidth().semantics { this.selected = chosen },
        if (touch) 48.dp else 40.dp, RectangleShape,
        PaddingValues(horizontal = space.medium + space.extraSmall), enabled,
        fill, if (selected) colors.chatPickerCurrent else colors.chatPickerHover,
        animatedHover = !selected,
    ) {
        val glyph = 14.dp
        // Short unselected rows keep the full text bounds of the original picker.
        // Reserve the check width only if adding it could change the line breaks.
        val reserve = if (selected) Modifier else Modifier.layout { child, bounds ->
            val narrow = (bounds.maxWidth - glyph.roundToPx()).coerceAtLeast(0)
            val wrap = bounds.hasBoundedWidth && child.maxIntrinsicWidth(Constraints.Infinity) > narrow
            val text = child.measure(if (wrap) Constraints.fixedWidth(narrow).copy(maxHeight = bounds.maxHeight) else bounds)
            layout(if (wrap) bounds.maxWidth else text.width, text.height) { text.placeRelative(0, 0) }
        }
        WizardText(name, Modifier.weight(1f).then(reserve), if (enabled) colors.chatInk else colors.textTertiary)
        if (selected) Image(rememberVectorPainter(TranscriptIcons.Check), null,
            Modifier.size(glyph), colorFilter = ColorFilter.tint(colors.chatToolMarker))
    }
}
