package ru.aequicor.uikit.components.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.CompletionMark
import ru.aequicor.uikit.motion.RollingCount
import ru.aequicor.uikit.motion.disclosureRotation
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun TodoListHeader(
    title: String,
    completedCount: Int,
    totalCount: Int,
    isAllComplete: Boolean,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val chevronRotation = disclosureRotation(isOpen)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .hoverAction(Aurora.shapes.medium, onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderIcon(isAllComplete = isAllComplete)
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = Aurora.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        DoneCount(
            completedCount = completedCount,
            totalCount = totalCount,
            isAllComplete = isAllComplete,
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = AuroraIcons.ChevronDown,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

@Composable
private fun HeaderIcon(isAllComplete: Boolean) {
    val colors = Aurora.colors
    CompletionMark(isAllComplete) { complete ->
        if (complete) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(colors.success, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AuroraIcons.Check,
                    contentDescription = null,
                    tint = colors.onSuccess,
                    modifier = Modifier.size(13.dp),
                )
            }
        } else {
            Icon(
                imageVector = AuroraIcons.Tasks,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun DoneCount(
    completedCount: Int,
    totalCount: Int,
    isAllComplete: Boolean,
) {
    val colors = Aurora.colors
    RollingCount(completedCount, isAllComplete) { completed, countColor ->
        Text(
            text = "$completed/$totalCount",
            style = Aurora.typography.caption.copy(fontFeatureSettings = "tnum"),
            color = countColor,
        )
    }
}
