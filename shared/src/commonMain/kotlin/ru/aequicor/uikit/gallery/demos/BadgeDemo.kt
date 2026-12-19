package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraBadge
import ru.aequicor.uikit.theme.Aurora

@Composable
fun BadgeDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraBadge(
                text = "New",
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
            AuroraBadge(text = "Beta")
            AuroraBadge(text = "12")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraBadge(
                text = "Done",
                containerColor = colors.success.copy(alpha = 0.15f),
                contentColor = colors.success,
            )
            AuroraBadge(
                text = "In review",
                containerColor = colors.warning.copy(alpha = 0.15f),
                contentColor = colors.warning,
            )
            AuroraBadge(
                text = "Blocked",
                containerColor = colors.danger.copy(alpha = 0.15f),
                contentColor = colors.danger,
            )
        }
    }
}
