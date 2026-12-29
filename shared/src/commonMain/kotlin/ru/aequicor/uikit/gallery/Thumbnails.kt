package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora

/** Static artwork keeps interactions, focus and timers out of the catalog grid. */
@Composable
internal fun MiniLabel(label: String, icon: ImageVector? = null) {
    val c = Aurora.colors
    Row(Modifier.background(c.primary, Aurora.shapes.pill).padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, null, Modifier.size(16.dp), c.onPrimary)
        Text(label, color = c.onPrimary, style = Aurora.typography.label)
    }
}

@Composable
internal fun MiniPanel(tasks: Boolean = false) {
    val c = Aurora.colors
    Column(Modifier.width(148.dp).background(c.surfaceContainer, Aurora.shapes.medium)
        .border(1.dp, c.border, Aurora.shapes.medium).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        for (w in listOf(74, 96, 52)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tasks) Icon(AuroraIcons.Check, null, Modifier.size(14.dp), c.success)
                Box(Modifier.size(w.dp, 7.dp).background(if (w == 74) c.primary else c.border, Aurora.shapes.pill))
            }
        }
    }
}

@Composable
internal fun MiniSwatches() {
    val c = Aurora.colors
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (color in listOf(c.primary, c.primaryContainer, c.success, c.warning, c.danger, c.info)) {
            Box(Modifier.size(24.dp, 40.dp).background(color, Aurora.shapes.small))
        }
    }
}
