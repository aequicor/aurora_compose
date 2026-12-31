package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.hexValue
import ru.aequicor.uikit.gallery.tokenTarget
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.roles

@Composable
fun ColorsDemo(modifier: Modifier = Modifier) {
    val c = Aurora.colors
    val swatches = c.roles()
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        for ((key, color) in swatches) {
            Row(Modifier.widthIn(min = 216.dp).weight(1f).tokenTarget("colors.$key").padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(color, Aurora.shapes.medium).border(1.dp, c.border, Aurora.shapes.medium))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(key, style = Aurora.typography.label, color = c.textPrimary)
                    Text(color.hexValue(), style = Aurora.typography.code, color = c.textSecondary)
                }
            }
        }
    }
}
