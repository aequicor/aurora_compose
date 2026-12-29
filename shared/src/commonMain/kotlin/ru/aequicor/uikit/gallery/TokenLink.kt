package ru.aequicor.uikit.gallery

import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.gallery.demos.MotionTokenVisual
import ru.aequicor.uikit.motion.MenuExitMillis
import ru.aequicor.uikit.motion.MenuOpenAlphaMillis
import ru.aequicor.uikit.motion.MenuOpenTransformMillis
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val LocalTargetToken = compositionLocalOf<Token?> { null }
internal val LocalOpenToken = compositionLocalOf<(Token) -> Unit> { {} }

@Composable
internal fun TokenLink(
    token: Token,
    onOpen: (Token) -> Unit,
    visible: Boolean? = null,
    hint: String? = null,
    showSample: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val sample = token.sample()
    val shape = Aurora.shapes.small
    val colors = Aurora.colors
    AuroraTooltip(hint ?: sample.text, visible = visible, leading = if (showSample) sample.visual else null) {
        Text(token.path, style = Aurora.typography.code, color = colors.primary,
            modifier = Modifier.semantics { stateDescription = hint ?: sample.text }
                .hoverEffect(shape, interactions, colors.navigationSelected, colors.navigationSelectedHover)
                .auroraClickable(shape, interactions) { onOpen(token) }
                .padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

/** Only an explicit token destination requests focus on arrival. */
@Composable
internal fun Modifier.tokenTarget(path: String): Modifier {
    if (LocalTargetToken.current?.path != path) return this
    val focus = remember { FocusRequester() }
    val scroll = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val margin = with(LocalDensity.current) { Aurora.spacing.extraExtraLarge.toPx() }
    var region by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(path) {
        focus.requestFocus()
        scroll.bringIntoView(region)
    }
    return testTag("token-$path").onSizeChanged {
        region = Rect(0f, -margin, it.width.toFloat(), it.height + margin)
    }.bringIntoViewRequester(scroll).focusRequester(focus)
        .onFocusChanged { focused = it.isFocused }.focusable()
        .background(if (focused) Aurora.colors.navigationSelected else Color.Transparent, Aurora.shapes.small)
}

internal fun Color.hexValue(): String {
    val hex = toArgb().toUInt().toString(16).uppercase().padStart(8, '0')
    return "#" + if (hex.startsWith("FF")) hex.drop(2) else hex
}

private fun Float.compact() = toString().removeSuffix(".0")
internal fun Dp.dpValue() = "${value.compact()} dp"
internal fun TextStyle.typeValue() = "${fontSize.value.compact()} / ${lineHeight.value.compact()} sp"

@Composable
internal fun Shape.cornerValue(): String {
    if (this == Aurora.shapes.pill) return "50%"
    if (this !is CornerBasedShape) return this::class.simpleName.orEmpty()
    val density = LocalDensity.current
    // Resolve both absolute and relative corner sizes without relying on debug strings.
    val radii = listOf(topStart, topEnd, bottomEnd, bottomStart).map { corner ->
        val px = corner.toPx(Size(100f, 100f), density)
        if (px != corner.toPx(Size(200f, 200f), density)) "${px.compact()}%"
        else with(density) { px.toDp().dpValue() }
    }
    return if (radii.distinct().size == 1) radii.first() else radii.joinToString(" / ")
}

@Composable
internal fun SpringSpec<Float>.springValue() =
    "${AuroraStrings.Stiffness.text} ${stiffness.compact()} · ${AuroraStrings.Damping.text} ${dampingRatio.compact()}"

@Composable
internal fun menuValue() =
    "${AuroraStrings.Open.text} $MenuOpenTransformMillis ms · α $MenuOpenAlphaMillis ms · ${AuroraStrings.Close.text} $MenuExitMillis ms"

private class TokenSample(val text: String, val visual: @Composable () -> Unit)

private fun Color.sample() = TokenSample(hexValue()) {
    val circle = Aurora.shapes.pill
    Box(Modifier.testTag("token-swatch").size(18.dp).background(this, circle)
        .border(1.dp, LocalContentColor.current.copy(alpha = .38f), circle))
}

@Composable
private fun Shape.sample() = TokenSample(cornerValue()) {
    Box(Modifier.size(40.dp, 32.dp).background(LocalContentColor.current, this))
}

private fun TextStyle.sample() = TokenSample(typeValue()) {
    Text("Aa", style = this, color = LocalContentColor.current)
}

private fun Dp.spacingSample() = TokenSample(dpValue()) {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(this + 2.dp, 14.dp)) {
        val stroke = 1.dp.toPx()
        val start = stroke
        val end = size.width - stroke
        drawLine(ink, Offset(start, center.y), Offset(end, center.y), stroke)
        for (x in listOf(start, end)) drawLine(ink, Offset(x, 0f), Offset(x, size.height), stroke * 2)
    }
}

@Composable
private fun Token.sample(): TokenSample = when (this) {
    Token.Primary -> Aurora.colors.primary.sample()
    Token.Surface -> Aurora.colors.surface.sample()
    Token.Inset -> Aurora.colors.surfaceInset.sample()
    Token.Secondary -> Aurora.colors.textSecondary.sample()
    Token.Text -> Aurora.colors.textPrimary.sample()
    Token.Error -> Aurora.colors.danger.sample()
    Token.Border -> Aurora.colors.border.sample()
    Token.FocusRing -> {
        val width = Aurora.focus.ringWidth
        TokenSample(width.dpValue()) {
            Box(Modifier.size(24.dp, 18.dp).border(width, LocalContentColor.current, Aurora.shapes.extraSmall))
        }
    }
    Token.Pill -> Aurora.shapes.pill.sample()
    Token.Small -> Aurora.shapes.small.sample()
    Token.Medium -> Aurora.shapes.medium.sample()
    Token.Large -> Aurora.shapes.large.sample()
    Token.Body -> Aurora.typography.body.sample()
    Token.Caption -> Aurora.typography.caption.sample()
    Token.LabelText -> Aurora.typography.label.sample()
    Token.ButtonLabel -> Aurora.typography.buttonLabel.sample()
    Token.Gap -> Aurora.spacing.small.spacingSample()
    Token.Padding -> Aurora.spacing.large.spacingSample()
    Token.Fast -> TokenSample(Aurora.motion.fast.toString()) { MotionTokenVisual(this) }
    Token.Slow -> TokenSample(Aurora.motion.slow.toString()) { MotionTokenVisual(this) }
    Token.Spring -> TokenSample(Aurora.motion.gentleSpring.springValue()) { MotionTokenVisual(this) }
    Token.Menu -> TokenSample(menuValue()) { MotionTokenVisual(this) }
}
