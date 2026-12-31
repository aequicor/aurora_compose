package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// Dropdown menu motion tokens.
@AuroraInternalApi
val MenuEaseOut = androidx.compose.animation.core.CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private const val MenuOpenScale = 0.94f
private const val MenuExitScale = 0.97f
@AuroraInternalApi
const val MenuOpenTransformMillis = 200
@AuroraInternalApi
const val MenuOpenAlphaMillis = 120
@AuroraInternalApi
const val MenuExitMillis = 120
private const val MenuReducedOpenMillis = 150
private const val MenuReducedExitMillis = 120
private val MenuOpenTravel = 6.dp
private val MenuExitTravel = 3.dp

// Layout glides: SPRING_LAYOUT { stiffness: 360, damping: 32, mass: 0.6 }
// converted to a unit-mass Compose spring.
private val HighlightGlideSpring = spring<Float>(
    dampingRatio = 1.0886621f,
    stiffness = 600f,
)

// Overlay entrance pops: SPRING_PANEL { stiffness: 420, damping: 40, mass: 0.5 }
// converted to a unit-mass Compose spring.
private val PanelPopSpring = spring<Float>(
    dampingRatio = 1.3801311f,
    stiffness = 840f,
)

@Stable
@AuroraInternalApi
class PanelTransitionState {
    val alpha = Animatable(0f)
    val scale = Animatable(MenuOpenScale)
    val travel = Animatable(0f)
    var present by mutableStateOf(false)

    suspend fun snapShown() {
        alpha.snapTo(1f)
        scale.snapTo(1f)
        travel.snapTo(0f)
    }

    suspend fun snapHidden(openTravelPx: Float) {
        alpha.snapTo(0f)
        scale.snapTo(MenuOpenScale)
        travel.snapTo(openTravelPx)
    }

    suspend fun snapReducedHidden() {
        alpha.snapTo(0f)
        scale.snapTo(1f)
        travel.snapTo(0f)
    }
}

@Stable
@AuroraInternalApi
class MenuHighlightState {
    val x = Animatable(0f)
    val y = Animatable(0f)
    val width = Animatable(0f)
    val height = Animatable(0f)
}


@Composable
@AuroraInternalApi
fun popupTransition(
    open: Boolean, instant: Boolean, reduceMotion: Boolean,
    onPrepare: () -> Unit,
): PanelTransitionState {
    val density = LocalDensity.current
    val openTravelPx = with(density) { MenuOpenTravel.toPx() }
    val exitTravelPx = with(density) { MenuExitTravel.toPx() }
    val transition = remember { PanelTransitionState() }

    LaunchedEffect(open, instant, reduceMotion) {
        if (open) {
            val fresh = !transition.present
            if (fresh) {
                onPrepare()
                when {
                    instant -> transition.snapShown()
                    reduceMotion -> transition.snapReducedHidden()
                    else -> transition.snapHidden(openTravelPx)
                }
                transition.present = true
            }
            if (instant) {
                if (!fresh) transition.snapShown()
                return@LaunchedEffect
            }
            if (reduceMotion) {
                transition.scale.snapTo(1f)
                transition.travel.snapTo(0f)
                transition.alpha.animateTo(1f, tween(MenuReducedOpenMillis, easing = MenuEaseOut))
            } else {
                coroutineScope {
                    launch { transition.alpha.animateTo(1f, tween(MenuOpenAlphaMillis, easing = MenuEaseOut)) }
                    launch { transition.scale.animateTo(1f, tween(MenuOpenTransformMillis, easing = MenuEaseOut)) }
                    launch { transition.travel.animateTo(0f, tween(MenuOpenTransformMillis, easing = MenuEaseOut)) }
                }
            }
        } else {
            if (!transition.present) return@LaunchedEffect
            if (instant) {
                transition.present = false
                return@LaunchedEffect
            }
            if (reduceMotion) {
                transition.scale.snapTo(1f)
                transition.travel.snapTo(0f)
                transition.alpha.animateTo(0f, tween(MenuReducedExitMillis, easing = MenuEaseOut))
            } else {
                coroutineScope {
                    launch { transition.alpha.animateTo(0f, tween(MenuExitMillis, easing = MenuEaseOut)) }
                    launch { transition.scale.animateTo(MenuExitScale, tween(MenuExitMillis, easing = MenuEaseOut)) }
                    launch { transition.travel.animateTo(exitTravelPx, tween(MenuExitMillis, easing = MenuEaseOut)) }
                }
            }
            transition.present = false
        }
    }

    observeMotion("dropdown-menu") {
        if (!transition.present) mapOf("alpha" to 0f)
        else mapOf("alpha" to transition.alpha.value, "scale" to transition.scale.value, "travel" to transition.travel.value)
    }
    return transition
}

@Composable
@AuroraInternalApi
fun glideHighlight(targetRect: Rect?, glide: Boolean, reduceMotion: Boolean): MenuHighlightState {
    val highlight = remember { MenuHighlightState() }
    var highlightVisible by remember { mutableStateOf(false) }

    LaunchedEffect(targetRect, glide, reduceMotion) {
        val rect = targetRect
        if (rect == null) {
            highlightVisible = false
            return@LaunchedEffect
        }
        val shouldAnimate = highlightVisible && glide && !reduceMotion
        highlightVisible = true
        if (!shouldAnimate) {
            highlight.x.snapTo(rect.left)
            highlight.y.snapTo(rect.top)
            highlight.width.snapTo(rect.width)
            highlight.height.snapTo(rect.height)
        } else {
            coroutineScope {
                launch { highlight.x.animateTo(rect.left, HighlightGlideSpring) }
                launch { highlight.y.animateTo(rect.top, HighlightGlideSpring) }
                launch { highlight.width.animateTo(rect.width, HighlightGlideSpring) }
                launch { highlight.height.animateTo(rect.height, HighlightGlideSpring) }
            }
        }
    }

    observeMotion("glide") { mapOf("y" to highlight.y.value) }
    return highlight
}

@Composable
@AuroraInternalApi
fun PopMark(visible: Boolean, reduceMotion: Boolean, content: @Composable () -> Unit) {
    val enter = if (reduceMotion) {
        fadeIn(tween(100))
    } else {
        fadeIn(PanelPopSpring) + scaleIn(PanelPopSpring, initialScale = 0.6f)
    }
    val exit = if (reduceMotion) {
        fadeOut(tween(100))
    } else {
        fadeOut(PanelPopSpring) + scaleOut(PanelPopSpring, targetScale = 0.6f)
    }
    AnimatedVisibility(
        visible = visible,
        enter = enter,
        exit = exit,
    ) {
        content()
    }
}

@Composable
@AuroraInternalApi
fun radioMark(checked: Boolean, reduceMotion: Boolean): Modifier {
    val spec = if (reduceMotion) tween<Float>(100) else PanelPopSpring
    val alphaState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spec,
        label = "radioCheckAlpha",
    )
    val scaleState = animateFloatAsState(
        targetValue = if (checked) 1f else 0.6f,
        animationSpec = spec,
        label = "radioCheckScale",
    )
    return Modifier.graphicsLayer {
        alpha = alphaState.value
        if (!reduceMotion) {
            scaleX = scaleState.value
            scaleY = scaleState.value
        }
    }
}
