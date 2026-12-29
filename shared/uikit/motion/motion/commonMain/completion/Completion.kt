package ru.aequicor.uikit.motion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import ru.aequicor.uikit.primitives.LocalCanvasText
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
internal fun strikeThrough(isCompleted: Boolean): Float {
    val motion = Aurora.motion
    LocalMotionFrame.current?.properties?.get("strike")?.let { return if (isCompleted) it else 0f }
    val strikeProgress by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = tween(
            durationMillis = motion.slow.toMillisInt(),
            delayMillis = 60,
            easing = motion.standardEasing,
        ),
        label = "strikeProgress",
    )
    observeMotion("todo-list") { mapOf("strike" to strikeProgress) }
    return strikeProgress
}

@Composable
internal fun RevealDetails(isOpen: Boolean, content: @Composable () -> Unit) {
    val motion = Aurora.motion
    AnimatedVisibility(
        visible = isOpen,
        enter = expandVertically(
            animationSpec = tween(motion.slow.toMillisInt(), easing = motion.enterEasing),
        ) + fadeIn(tween(motion.normal.toMillisInt())),
        exit = shrinkVertically(
            animationSpec = tween(motion.normal.toMillisInt(), easing = motion.exitEasing),
        ) + fadeOut(tween(motion.fast.toMillisInt())),
    ) {
        val moving = transition.currentState != EnterExitState.Visible || transition.targetState != EnterExitState.Visible
        CompositionLocalProvider(LocalCanvasText provides (moving || LocalCanvasText.current)) {
            content()
        }
    }
}

@Composable
internal fun disclosureRotation(isOpen: Boolean): Float {
    val motion = Aurora.motion
    val chevronRotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = tween(motion.normal.toMillisInt(), easing = motion.standardEasing),
        label = "chevronRotation",
    )
    return chevronRotation
}

@Composable
internal fun CompletionMark(isAllComplete: Boolean, content: @Composable (Boolean) -> Unit) {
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
        content(complete)
    }
}

@Composable
internal fun RollingCount(completedCount: Int, isAllComplete: Boolean, content: @Composable (Int, Color) -> Unit) {
    val motion = Aurora.motion
    val colors = Aurora.colors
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
        content(completed, countColor)
    }
}

@Composable
internal fun <T> MorphStatus(status: T, modifier: Modifier, content: @Composable (T) -> Unit) {
    val motion = Aurora.motion
    AnimatedContent(
        targetState = status,
        modifier = modifier,
        transitionSpec = {
            (scaleIn(motion.gentleSpring) + fadeIn(tween(motion.fast.toMillisInt()))) togetherWith
                (scaleOut(targetScale = 0.6f, animationSpec = tween(motion.fast.toMillisInt())) +
                    fadeOut(tween(motion.fast.toMillisInt())))
        },
        label = "todoStatusIcon",
    ) { currentStatus ->
        content(currentStatus)
    }
}

@Composable
internal fun progressArc(progress: Float?): Pair<Float, Modifier> {
    val motion = Aurora.motion
    val isIndeterminate = progress == null
    val animatedProgress by animateFloatAsState(
        targetValue = progress ?: 0.68f,
        animationSpec = tween(motion.slow.toMillisInt(), easing = motion.standardEasing),
        label = "todoProgress",
    )
    val rotationTransition = rememberInfiniteTransition()
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "todoIndeterminateRotation",
    )
    val rotationModifier = if (isIndeterminate) {
        Modifier.graphicsLayer { rotationZ = rotation }
    } else {
        Modifier
    }
    return animatedProgress to rotationModifier
}
