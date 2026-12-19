package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora

@Composable
fun IconsDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val icons: List<ImageVector> = listOf(
        AuroraIcons.Sparkles,
        AuroraIcons.Sun,
        AuroraIcons.Moon,
        AuroraIcons.Aurora,
        AuroraIcons.Home,
        AuroraIcons.Search,
        AuroraIcons.Add,
        AuroraIcons.Check,
        AuroraIcons.Close,
        AuroraIcons.Code,
        AuroraIcons.Image,
        AuroraIcons.Star,
        AuroraIcons.GridView,
        AuroraIcons.Widgets,
        AuroraIcons.Palette,
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        icons.chunked(5).forEach { rowIcons ->
            Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                rowIcons.forEach { icon ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(colors.surfaceContainer, Aurora.shapes.small)
                            .border(1.dp, colors.border, Aurora.shapes.small),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
