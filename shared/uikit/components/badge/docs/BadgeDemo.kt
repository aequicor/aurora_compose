package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraBadge
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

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
                text = AuroraStrings.New.text,
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
            AuroraBadge(text = AuroraStrings.Beta.text)
            AuroraBadge(text = "12")
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        ) {
            AuroraBadge(
                text = AuroraStrings.Done.text,
                containerColor = colors.success.copy(alpha = 0.15f),
                contentColor = colors.success,
            )
            AuroraBadge(
                text = AuroraStrings.Review.text,
                containerColor = colors.warning.copy(alpha = 0.15f),
                contentColor = colors.warning,
            )
            AuroraBadge(
                text = AuroraStrings.Blocked.text,
                containerColor = colors.danger.copy(alpha = 0.15f),
                contentColor = colors.danger,
            )
        }
    }
}
