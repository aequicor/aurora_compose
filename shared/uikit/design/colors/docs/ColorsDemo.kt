package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora

@Composable
fun ColorsDemo(modifier: Modifier = Modifier) {
    val c = Aurora.colors
    val swatches = with(c) {
        listOf(
            "primary" to primary, "onPrimary" to onPrimary, "primaryContainer" to primaryContainer,
            "onPrimaryContainer" to onPrimaryContainer, "background" to background, "surface" to surface,
            "surfaceContainer" to surfaceContainer, "surfaceInset" to surfaceInset, "border" to border,
            "borderStrong" to borderStrong, "textPrimary" to textPrimary, "textSecondary" to textSecondary,
            "textTertiary" to textTertiary, "success" to success, "onSuccess" to onSuccess,
            "warning" to warning, "danger" to danger, "info" to info,
            "navigationSelected" to navigationSelected, "navigationHover" to navigationHover,
            "navigationSelectedHover" to navigationSelectedHover, "chatBackdrop" to chatBackdrop,
            "menuSurface" to menuSurface,
        )
    }
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        for ((key, color) in swatches) {
            Row(Modifier.widthIn(min = 216.dp).weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(color, Aurora.shapes.medium).border(1.dp, c.border, Aurora.shapes.medium))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(key, style = Aurora.typography.label, color = c.textPrimary)
                    val hex = color.toArgb().toUInt().toString(16).uppercase().padStart(8, '0')
                    Text("#" + if (hex.startsWith("FF")) hex.drop(2) else hex, style = Aurora.typography.code, color = c.textSecondary)
                }
            }
        }
    }
}
