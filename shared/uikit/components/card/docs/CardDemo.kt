package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraBadge
import ru.aequicor.uikit.components.AuroraCard
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.motion.FadeDetails
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun CardDemo(modifier: Modifier = Modifier, initiallyExpanded: Boolean = false) {
    val colors = Aurora.colors
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    AuroraCard(
        onClick = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Aurora.spacing.large),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(colors.primaryContainer, Aurora.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AuroraIcons.Sparkles,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(Aurora.spacing.medium))
            Column {
                Text(
                    text = "AuroraCard",
                    style = Aurora.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (expanded) Label("Свернуть", "Collapse").text else Label("Раскрыть", "Expand").text,
                    style = Aurora.typography.caption,
                    color = colors.textTertiary,
                )
            }
        }
        FadeDetails(expanded) {
            Column {
                Spacer(Modifier.height(Aurora.spacing.medium))
                Text(
                    text = AuroraStrings.CardBody.text,
                    style = Aurora.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(Aurora.spacing.medium))
                AuroraBadge(
                    text = AuroraStrings.Stable.text,
                    containerColor = colors.success.copy(alpha = 0.15f),
                    contentColor = colors.success,
                )
            }
        }
    }
}
