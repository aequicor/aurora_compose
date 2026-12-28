package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun TemplatesDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
    ) {
        MiniScreen(label = AuroraStrings.Catalog.text) {
            Box(
                Modifier
                    .fillMaxWidth(0.7f)
                    .height(7.dp)
                    .background(colors.borderStrong, Aurora.shapes.pill),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniTile(modifier = Modifier.weight(1f))
                MiniTile(modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniTile(modifier = Modifier.weight(1f))
                MiniTile(modifier = Modifier.weight(1f))
            }
        }
        MiniScreen(label = AuroraStrings.Detail.text) {
            Box(
                Modifier
                    .fillMaxWidth(0.5f)
                    .height(7.dp)
                    .background(colors.borderStrong, Aurora.shapes.pill),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .background(
                                color = if (index == 0) colors.primary else colors.surfaceInset,
                                shape = Aurora.shapes.pill,
                            ),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(colors.surfaceInset, Aurora.shapes.extraSmall),
            )
        }
    }
}

@Composable
private fun MiniTile(modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(22.dp)
            .background(Aurora.colors.surfaceInset, Aurora.shapes.extraSmall),
    )
}

@Composable
private fun MiniScreen(
    label: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .width(96.dp)
                .height(96.dp)
                .background(Aurora.colors.surfaceContainer, Aurora.shapes.small)
                .border(1.dp, Aurora.colors.border, Aurora.shapes.small)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            content = content,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = Aurora.typography.caption,
            color = Aurora.colors.textTertiary,
        )
    }
}
