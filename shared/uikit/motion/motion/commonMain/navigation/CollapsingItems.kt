package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import kotlin.math.roundToInt

private val RevealEase = CubicBezierEasing(.16f, 1f, .3f, 1f)
private val RevealShape = RoundedCornerShape(8.dp)

/**
 * Reveal a full-width menu through a moving clip. Wrapping nested labels at
 * every intermediate width changes the scroll range during navigation.
 */
@Composable
@AuroraInternalApi
fun Modifier.sidebarViewport(rail: Boolean, full: Dp): Modifier {
    val collapsed = 68.dp
    val width = animateDpAsState(
        targetValue = if (rail) collapsed else full,
        animationSpec = if (Aurora.motion.normal.inWholeMilliseconds == 0L) snap()
            else spring(stiffness = 380f / .75f, dampingRatio = 1.037f),
        label = "sidebarWidth",
    )
    return clipToBounds().layout { measurable, constraints ->
        val viewport = constraints.constrainWidth(width.value.roundToPx())
        val contentWidth = if (rail && viewport == collapsed.roundToPx()) viewport
            else constraints.constrainWidth(full.roundToPx())
        val content = measurable.measure(constraints.copy(minWidth = contentWidth, maxWidth = contentWidth))
        layout(viewport, content.height) { content.placeRelative(0, 0) }
    }
}

@Composable
@AuroraInternalApi
fun Modifier.sidebarLabel(rail: Boolean, reduced: Boolean): Modifier {
    val fraction by animateFloatAsState(
        if (rail) 0f else 1f,
        if (reduced) snap() else tween(if (rail) 120 else 200, if (rail) 0 else 80, RevealEase),
        label = "sidebarLabel",
    )
    return graphicsLayer {
        alpha = fraction
        translationX = if (reduced) 0f else -4.dp.toPx() * (1f - fraction)
    }
}

@Composable
@AuroraInternalApi
fun Modifier.navigationPress(pressed: Boolean, reduced: Boolean): Modifier {
    val scale by animateFloatAsState(
        if (pressed && !reduced) .98f else 1f,
        if (reduced) snap() else spring(stiffness = 500f / .6f, dampingRatio = .866f, visibilityThreshold = .0001f),
        label = "navigationPress",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
@AuroraInternalApi
fun Modifier.disclosureIndicator(expanded: Boolean, reduced: Boolean): Modifier {
    val inspected = LocalMotionFrame.current?.properties?.get("reveal")
    if (inspected != null) return graphicsLayer { rotationZ = 90f * inspected }
    val angle by animateFloatAsState(
        if (expanded) 90f else 0f,
        if (reduced) snap() else spring(stiffness = 600f, dampingRatio = 1.08866f),
        label = "disclosure",
    )
    return graphicsLayer { rotationZ = angle }
}

/** A single transition owns the parent and all its children, including reversals. */
@AuroraInternalApi
class CollapsingMotion(
    private val transition: Transition<Boolean>?,
    private val reduced: Boolean,
) {
    @Composable
    fun item(index: Int, count: Int): Modifier {
        val frame = LocalMotionFrame.current
        val enterDelay = 35 + 45 * index.coerceAtMost(5)
        val exitDelay = 25 * (count - index - 1).coerceAtMost(5)
        val progress = if (frame != null && transition == null) {
            if (frame.reversing) 1f - RevealEase.transform(((frame.elapsedMs - exitDelay) / 140f).coerceIn(0f, 1f))
            else RevealEase.transform(((frame.elapsedMs - enterDelay) / 180f).coerceIn(0f, 1f))
        } else requireNotNull(transition).animateFloat(
            transitionSpec = {
                when {
                    reduced -> snap()
                    targetState -> tween(180, enterDelay, RevealEase)
                    else -> tween(140, exitDelay, RevealEase)
                }
            },
            label = "item-$index",
        ) { if (it) 1f else 0f }.value
        return Modifier.graphicsLayer {
            val value = progress.coerceIn(0f, 1f)
            alpha = value
            translationY = -6.dp.toPx() * (1f - value)
            val radius = 3.dp.toPx() * (1f - value)
            renderEffect = if (radius > .1f && value > 0f) BlurEffect(radius, radius) else null
        }
    }
}

@Composable
@AuroraInternalApi
fun CollapsingGroup(expanded: Boolean, reduced: Boolean, content: @Composable CollapsingMotion.() -> Unit) {
    val inspected = LocalMotionFrame.current?.properties?.get("reveal")
    if (inspected != null) {
        if (inspected > 0f) RevealContent(inspected, reduced, CollapsingMotion(null, reduced), content)
        return
    }
    val transition = updateTransition(expanded, label = "group")
    val reveal by transition.animateFloat(
        transitionSpec = {
            if (reduced) tween(120) else tween(if (targetState) 200 else 140, easing = RevealEase)
        },
        label = "reveal",
    ) { if (it) 1f else 0f }
    observeMotion("collapse") { mapOf("reveal" to reveal) }
    if (expanded || transition.currentState || transition.isRunning) {
        val motion = remember(transition, reduced) { CollapsingMotion(transition, reduced) }
        RevealContent(reveal, reduced, motion, content)
    }
}

@Composable
private fun RevealContent(
    reveal: Float, reduced: Boolean, motion: CollapsingMotion,
    content: @Composable CollapsingMotion.() -> Unit,
) {
    Box(
        Modifier.graphicsLayer {
            clip = true
            shape = RevealShape
        }.layout { measurable, constraints ->
            val child = measurable.measure(constraints)
            val fraction = if (reduced) 1f else reveal.coerceIn(0f, 1f)
            layout(child.width, (child.height * fraction).roundToInt()) {
                child.placeRelativeWithLayer(0, 0) {
                    alpha = reveal.coerceIn(0f, 1f)
                }
            }
        }
    ) { motion.content() }
}
