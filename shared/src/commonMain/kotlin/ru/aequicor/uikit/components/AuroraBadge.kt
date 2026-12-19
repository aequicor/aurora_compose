package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
        modifier = modifier
            .background(containerColor, Aurora.shapes.pill)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
