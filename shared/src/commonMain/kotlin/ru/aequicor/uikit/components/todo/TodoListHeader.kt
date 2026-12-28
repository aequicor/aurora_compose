package ru.aequicor.uikit.components.todo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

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
    val motion = Aurora.motion
    val chevronRotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = tween(motion.normal.toMillisInt(), easing = motion.standardEasing),
        label = "chevronRotation",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle,
            )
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
    val motion = Aurora.motion
    AnimatedContent(
        targetState = isAllComplete,
        transitionSpec = {
            (scaleIn(motion.bouncySpring) + fadeIn(tween(motion.fast.toMillisInt()))) togetherWith
                (scaleOut(targetScale = 0.5f, animationSpec = tween(motion.fast.toMillisInt())) +
                    fadeOut(tween(motion.fast.toMillisInt())))
        },
        label = "todoHeaderIcon",
    ) { complete ->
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
    val motion = Aurora.motion
    val countColor by animateColorAsState(
        targetValue = if (isAllComplete) colors.success else colors.textTertiary,
        animationSpec = tween(motion.normal.toMillisInt()),
        label = "doneCountColor",
    )
    AnimatedContent(
        targetState = completedCount,
        transitionSpec = {
            (slideInVertically(tween(motion.normal.toMillisInt())) { -it } +
                fadeIn(tween(motion.normal.toMillisInt()))) togetherWith
                (slideOutVertically(tween(motion.fast.toMillisInt())) { it } +
                    fadeOut(tween(motion.fast.toMillisInt())))
        },
        label = "doneCount",
    ) { completed ->
        Text(
            text = "$completed/$totalCount",
            style = Aurora.typography.caption.copy(fontFeatureSettings = "tnum"),
            color = countColor,
        )
    }
}
