package ru.aequicor.uikit.motion

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Position is in popup coordinates. It can be the top or bottom edge, or an
 * interior point if the anchor has been clamped to the window. */
@Stable
internal class MessageMenuMotion(
    val replacesBadge: Boolean, private val progress: State<Float>,
) {
    var anchorInPanel by mutableStateOf<IntOffset?>(null)
    val visible by derivedStateOf { progress.value > 0f }

    val surface: Modifier = if (replacesBadge) Modifier.drawWithCache {
        val clip = Path()
        val start = 12.dp.toPx()
        val end = 8.dp.toPx()
        onDrawWithContent {
            val t = progress.value
            if (t >= 1f) {
                drawContent()
            } else {
                val position = anchorInPanel ?: IntOffset.Zero
                clip.rewind()
                clip.addRoundRect(RoundRect(
                    lerp(position.x - start, 0f, t), lerp(position.y - start, 0f, t),
                    lerp(position.x + start, size.width, t), lerp(position.y + start, size.height, t),
                    CornerRadius(lerp(start, end, t)),
                ))
                clipPath(clip) { this@onDrawWithContent.drawContent() }
            }
        }
    } else Modifier.graphicsLayer { alpha = progress.value }

    val items: Modifier = if (replacesBadge) Modifier.graphicsLayer {
        alpha = (progress.value * 4f - 3f).coerceIn(0f, 1f)
    } else Modifier
}

@Composable
internal fun rememberMessageMenuMotion(open: Boolean, replacesBadge: Boolean, incoming: Boolean): MessageMenuMotion {
    val normal = Aurora.motion.normal.toMillisInt()
    // Preserve the AI Studio 160 ms expansion and 220 ms context fade at the default profile.
    val spec = if (replacesBadge) tween<Float>(normal * 2 / 3, easing = LinearOutSlowInEasing)
        else tween(normal * 11 / 12)
    val frame = LocalMotionFrame.current?.takeIf { incoming && it.scenario == "chat-menu" }
    val target = frame?.properties?.get("reveal") ?: if (open) 1f else 0f
    val progress = if (normal == 0 || frame != null) rememberUpdatedState(target) else
        animateFloatAsState(target, spec, label = "message menu")
    if (incoming) observeMotion("chat-menu") {
        val value = progress.value
        mapOf("reveal" to value, "alpha" to (value * 4f - 3f).coerceIn(0f, 1f))
    }
    return remember(replacesBadge, progress) { MessageMenuMotion(replacesBadge, progress) }
}
