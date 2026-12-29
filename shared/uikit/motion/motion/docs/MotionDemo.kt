package ru.aequicor.uikit.gallery.demos

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.illustrations.AuroraBlobs
import ru.aequicor.uikit.motion.DrawerTransition
import ru.aequicor.uikit.motion.PageTransition
import ru.aequicor.uikit.motion.ScrimTransition
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
fun MotionDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    val spacing = Aurora.spacing
    var isDotRight by remember { mutableStateOf(false) }
    val dotProgress by animateFloatAsState(
        targetValue = if (isDotRight) 1f else 0f,
        animationSpec = motion.bouncySpring,
        label = "motionDemoDot",
    )
    val pulseTransition = rememberInfiniteTransition()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.large),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(30.dp)
                .hoverAction(Aurora.shapes.pill, colors.border, colors.borderStrong) {
                    isDotRight = !isDotRight
                },
        ) {
            val travel = maxWidth - 26.dp
            Box(
                modifier = Modifier
                    .offset(x = travel * dotProgress)
                    .size(22.dp)
                    .background(colors.primary, CircleShape)
                    .align(Alignment.CenterStart),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
            listOf(motion.fast, motion.normal, motion.slow).forEach { duration ->
                val pulse by pulseTransition.animateFloat(
                    initialValue = 0.7f,
                    targetValue = 1.3f,
                    animationSpec = infiniteRepeatable(
                        tween(duration.toMillisInt(), easing = motion.standardEasing),
                    ),
                    label = "motionDemoPulse",
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .background(colors.success, CircleShape),
                )
            }
        }
        Text(Label("Нажмите на дорожку для запуска пружины.", "Tap the track to run the spring.").text,
            style = Aurora.typography.label)
        Text("fast  ${motion.fast}   ·   normal  ${motion.normal}   ·   slow  ${motion.slow}   ·   emphasized  ${motion.emphasized}",
            style = Aurora.typography.code)
        for ((name, curve) in listOf("standard" to motion.standardEasing, "enter" to motion.enterEasing, "exit" to motion.exitEasing)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(name, modifier = Modifier.width(76.dp), style = Aurora.typography.code)
                Canvas(Modifier.fillMaxWidth(.72f).height(48.dp)) {
                    val path = Path().apply {
                        moveTo(0f, size.height)
                        for (i in 1..100) {
                            val t = i / 100f
                            lineTo(t * size.width, (1f - curve.transform(t)) * size.height)
                        }
                    }
                    drawPath(path, colors.primary, style = Stroke(2.dp.toPx()))
                }
            }
        }
        for ((name, spec) in listOf("gentle" to motion.gentleSpring, "bouncy" to motion.bouncySpring)) {
            Text("$name · stiffness ${spec.stiffness} · damping ${spec.dampingRatio}", style = Aurora.typography.code)
        }
        var drawer by remember { mutableStateOf(false) }
        AuroraButton(Label("Переход навигации", "Navigation transition").text, { drawer = !drawer })
        Box(Modifier.fillMaxWidth().height(124.dp).clip(Aurora.shapes.medium).background(colors.surfaceInset)) {
            PageTransition(drawer) { open ->
                if (!open) AuroraBlobs(Modifier.fillMaxWidth().height(124.dp))
            }
            ScrimTransition(drawer) { Box(Modifier.fillMaxWidth().height(124.dp).background(colors.textPrimary.copy(alpha = .12f))) }
            DrawerTransition(drawer) {
                Box(Modifier.fillMaxWidth(.56f).height(124.dp).background(colors.surfaceContainer).padding(14.dp)) {
                    Text(Label("Навигация", "Navigation").text, style = Aurora.typography.titleMedium)
                }
            }
        }
    }
}
