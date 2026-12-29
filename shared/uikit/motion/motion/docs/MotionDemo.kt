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
import androidx.compose.foundation.layout.FlowRow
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
import ru.aequicor.uikit.illustrations.AuroraBlobs
import ru.aequicor.uikit.motion.DrawerTransition
import ru.aequicor.uikit.motion.PageTransition
import ru.aequicor.uikit.motion.ScrimTransition
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.gallery.Token
import ru.aequicor.uikit.gallery.springValue
import ru.aequicor.uikit.gallery.tokenTarget
import ru.aequicor.uikit.gallery.menuValue
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun MotionDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    val spacing = Aurora.spacing
    var isDotRight by remember { mutableStateOf(false) }
    val pulseTransition = rememberInfiniteTransition()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.large),
    ) {
        SpringTrack(isDotRight) { isDotRight = !isDotRight }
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
        Text(AuroraStrings.SpringHint.text,
            style = Aurora.typography.label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            for ((key, name, duration) in listOf(
                Triple("fast", AuroraStrings.Fast, motion.fast),
                Triple("normal", AuroraStrings.Normal, motion.normal),
                Triple("slow", AuroraStrings.Slow, motion.slow),
                Triple("emphasized", AuroraStrings.Emphasized, motion.emphasized),
            )) {
                Text("${name.text}  $duration", Modifier.tokenTarget("motion.$key").padding(spacing.extraSmall),
                    style = Aurora.typography.code)
            }
        }
        val curves = listOf(
            AuroraStrings.Standard.text to motion.standardEasing,
            AuroraStrings.Enter.text to motion.enterEasing,
            AuroraStrings.Exit.text to motion.exitEasing,
        )
        for ((name, curve) in curves) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(name, modifier = Modifier.weight(1f), style = Aurora.typography.code)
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
        Text("${AuroraStrings.Gentle.text} · ${motion.gentleSpring.springValue()}",
            Modifier.tokenTarget(Token.Spring.path).padding(spacing.extraSmall), style = Aurora.typography.code)
        Text("${AuroraStrings.Bouncy.text} · ${motion.bouncySpring.springValue()}", style = Aurora.typography.code)
        Text("menu · ${menuValue()}", Modifier.tokenTarget(Token.Menu.path).padding(spacing.extraSmall),
            style = Aurora.typography.code)
        var drawer by remember { mutableStateOf(false) }
        AuroraButton(AuroraStrings.NavigationTransition.text, { drawer = !drawer })
        Box(Modifier.fillMaxWidth().height(124.dp).clip(Aurora.shapes.medium).background(colors.surfaceInset)) {
            PageTransition(drawer) { open ->
                if (!open) AuroraBlobs(Modifier.fillMaxWidth().height(124.dp))
            }
            ScrimTransition(drawer) { Box(Modifier.fillMaxWidth().height(124.dp).background(colors.textPrimary.copy(alpha = .12f))) }
            DrawerTransition(drawer) {
                Box(Modifier.fillMaxWidth(.56f).height(124.dp).background(colors.surfaceContainer).padding(14.dp)) {
                    Text(AuroraStrings.Navigation.text, style = Aurora.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
internal fun SpringTrack(isDotRight: Boolean, onClick: () -> Unit) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    val dotProgress by animateFloatAsState(
        targetValue = if (isDotRight) 1f else 0f,
        animationSpec = motion.bouncySpring,
        label = "motionDemoDot",
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .height(30.dp)
            .hoverAction(Aurora.shapes.pill, colors.border, colors.borderStrong) {
                onClick()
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
}
