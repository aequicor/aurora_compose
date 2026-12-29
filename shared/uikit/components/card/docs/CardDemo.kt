package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.FadeDetails
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun CardDemo(
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    previewExpanded: Boolean? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onExpandedChange: ((Boolean) -> Unit)? = null,
    title: String = "AuroraCard",
    padding: Int? = null,
    clickable: Boolean = true,
    compact: Boolean = false,
) {
    val colors = Aurora.colors
    var open by remember { mutableStateOf(initiallyExpanded) }
    val expanded = previewExpanded ?: open
    val toggle = { if (onExpandedChange == null) open = !open else onExpandedChange(!expanded) }
    AuroraCard(
        onClick = if (clickable) toggle else null,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(padding?.dp ?: if (compact) Aurora.spacing.medium else Aurora.spacing.large),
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
                    text = title,
                    style = Aurora.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (expanded) AuroraStrings.Collapse.text else AuroraStrings.Expand.text,
                    style = Aurora.typography.caption,
                    color = colors.textTertiary,
                )
            }
        }
        FadeDetails(expanded) {
            Column {
                Spacer(Modifier.height(Aurora.spacing.medium))
                Text(
                    text = if (compact) AuroraStrings.CardSubtitle.text else AuroraStrings.CardBody.text,
                    style = Aurora.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(Aurora.spacing.medium))
                AuroraBadge(
                    text = AuroraStrings.Stable.text,
                    modifier = badgeWidth(AuroraStrings.Stable),
                    containerColor = colors.success.copy(alpha = 0.15f),
                    contentColor = colors.success,
                )
            }
        }
    }
}
