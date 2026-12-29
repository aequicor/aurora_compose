package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Aurora.colors.surfaceInset,
    contentColor: Color = Aurora.colors.textTertiary,
) {
    Text(
        text = text,
        style = Aurora.typography.caption,
        color = contentColor,
        textAlign = TextAlign.Center,
        modifier = modifier
            .background(containerColor, Aurora.shapes.pill)
            .padding(horizontal = Aurora.spacing.small, vertical = Aurora.spacing.tiny)
            .smoothContentSize(),
    )
}
