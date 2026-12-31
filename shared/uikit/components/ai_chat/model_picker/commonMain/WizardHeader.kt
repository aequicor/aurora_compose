package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.TranscriptIcons
import ru.aequicor.uikit.chat.chatIsland
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

internal data class WizardAnchor(val panel: IntRect, val cell: IntRect, val origin: Int)

@Composable
internal fun Modifier.wizardSurface(face: Color): Modifier {
    val shape = Aurora.shapes.small
    val colors = Aurora.colors
    return dropShadow(shape, Shadow(9.dp, colors.chatHeaderShadow, offset = DpOffset(0.dp, 3.dp)))
        .dropShadow(shape, Shadow(2.dp, colors.chatHeaderContact, offset = DpOffset(0.dp, 1.dp)))
        .background(face, shape).clip(shape)
}

@Composable
internal fun WizardButton(
    label: String,
    action: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    shape: Shape = Aurora.shapes.small,
    inset: PaddingValues = PaddingValues(0.dp),
    enabled: Boolean = true,
    fill: Color = Color.Transparent,
    hover: Color = Aurora.colors.chatPickerHover,
    animatedHover: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val surface = if (animatedHover && enabled) {
        Modifier.hoverEffect(shape, interactions, fill, hover)
    } else {
        val hovered by interactions.collectIsHoveredAsState()
        Modifier.clip(shape).background(if (enabled && hovered) hover else fill)
    }
    Row(modifier.heightIn(min = height).widthIn(min = 32.dp)
        .then(surface)
        .semantics { contentDescription = label }
        .auroraClickable(shape, interactions, enabled = enabled, onClick = action)
        .padding(inset).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
internal fun WizardText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Aurora.colors.chatInk,
    style: TextStyle = Aurora.typography.label,
    maxLines: Int = Int.MAX_VALUE,
    onLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    BasicText(text, modifier, style.copy(color = color, platformStyle = null),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis, onTextLayout = onLayout)
}

@Composable
internal fun WizardHeader(
    values: Map<WizardStep, String>,
    current: WizardStep?,
    modifier: Modifier,
    enabled: Boolean,
    solid: Boolean,
    open: (WizardStep) -> Unit,
    popup: @Composable (WizardStep, WizardAnchor, Boolean) -> Unit,
) {
    val touch = getPlatform().usesTouchLayout
    val colors = Aurora.colors
    val space = Aurora.spacing.small
    val title = S.ChatSettings.text
    val lock = S.ChatConfigLock.text
    val active = current?.let { step -> values.keys.lastOrNull { it.ordinal <= step.ordinal } }
    var panel by remember { mutableStateOf(IntRect.Zero) }
    var origin by remember { mutableIntStateOf(0) }
    var opener by remember { mutableStateOf<WizardStep?>(null) }
    val bounds = remember { mutableStateMapOf<WizardStep, IntRect>() }
    val focus = remember { WizardStep.entries.associateWith { FocusRequester() } }
    LaunchedEffect(current) {
        if (current == null) {
            opener?.takeIf { it in values && enabled }?.let { focus.getValue(it).requestFocus() }
            opener = null
        }
    }
    if (values.isEmpty()) return
    val surface = if (solid) Modifier.chatIsland(Aurora.shapes.small, glass = true)
        else Modifier.wizardSurface(colors.chatComposer.copy(alpha = .72f))
    Box(modifier.onGloballyPositioned {
        origin = it.positionInWindow().x.toInt()
        panel = it.boundsInWindow().roundToIntRect()
    }.testTag("chat-settings").semantics {
        contentDescription = title
        if (!enabled) {
            disabled()
            stateDescription = lock
        }
    }) {
        BoxWithConstraints {
            // Reduce the padding first, then let the row scroll. Shrinking each
            // label to an equal share truncated even short model names at 320 dp.
            val compact = maxWidth < 320.dp
            val narrow = maxWidth < 280.dp
            val pad = when {
                narrow -> space / 4
                compact -> space / 2
                else -> space
            }
            val gap = when {
                narrow -> 1.dp
                compact -> 3.dp
                else -> 6.dp
            }
            val glyph = when {
                narrow -> 10.dp
                compact -> 12.dp
                else -> 14.dp
            }
            val labelStyle = if (narrow) Aurora.typography.caption else Aurora.typography.label
            val condensed = solid && maxWidth < 440.dp && WizardStep.Model in values
            val target = if (touch) 48.dp else 32.dp
            val segment = (maxWidth - (target + if (touch) 0.dp else 1.dp) * (values.size - 1)
                - if (touch) space * 2 else 0.dp).coerceAtLeast(target)
            ParameterLayout(surface.horizontalScroll(rememberScrollState())
                .then(if (touch) Modifier.padding(horizontal = if (narrow) space / 2 else space) else Modifier)) {
                values.entries.forEachIndexed { index, (step, value) ->
                    key(step) {
                        val label = value.ifBlank { step.label.text }
                        val anchor = remember { BringIntoViewRequester() }
                        val selected = active == step
                        val iconOnly = condensed && step != WizardStep.Model
                        var clipped by remember(label) { mutableStateOf(false) }
                        var textBounds by remember { mutableStateOf(IntRect.Zero) }
                        val outside = textBounds.left < panel.left || textBounds.right > panel.right
                        if (index > 0 && !touch) {
                            Box(Modifier.size(1.dp, 16.dp).background(colors.chatPickerTrack))
                        }
                        AuroraTooltip(label,
                            modifier = Modifier.bringIntoViewRequester(anchor).onGloballyPositioned {
                                bounds[step] = it.boundsInWindow(clipBounds = false).roundToIntRect()
                            },
                            visible = if (!touch && current == null && (condensed || clipped || outside)) null else false,
                        ) {
                            WizardButton(
                                "${step.label.text}, $label",
                                { opener = step; open(step) },
                                Modifier.testTag(step.tag).focusRequester(focus.getValue(step))
                                    .then(if (iconOnly) Modifier.width(target) else Modifier),
                                height = if (touch) 48.dp else 32.dp,
                                shape = if (touch) Aurora.shapes.small else RectangleShape,
                                enabled = enabled,
                                inset = if (condensed) PaddingValues(horizontal = space / 2) else PaddingValues(
                                    start = if (!touch && index == 0) pad * 2 else pad,
                                    end = if (!touch && index == values.size - 1) pad * 2 else pad,
                                ),
                            ) {
                                if (iconOnly) {
                                    Icon(if (step == WizardStep.Engine) AuroraIcons.Terminal else AuroraIcons.Brain,
                                        null, Modifier.size(16.dp), tint = colors.chatInk)
                                    return@WizardButton
                                }
                                if (condensed) {
                                    Box(Modifier.widthIn(max = segment - space)) {
                                        WizardText(label, Modifier.horizontalScroll(rememberScrollState()),
                                            style = if (compact) Aurora.typography.bodySmall else Aurora.typography.label)
                                    }
                                    return@WizardButton
                                }
                                WizardText(label,
                                    Modifier.weight(1f, fill = false).widthIn(max = 220.dp)
                                        .onGloballyPositioned { textBounds = it.boundsInWindow(clipBounds = false).roundToIntRect() },
                                    color = if (selected) colors.chatQuoteReplyAccent else colors.chatInk,
                                    style = labelStyle, maxLines = 1,
                                    onLayout = { clipped = it.hasVisualOverflow || it.lineCount > 0 && it.isLineEllipsized(0) })
                                Spacer(Modifier.width(gap))
                                Box(Modifier.size(glyph)) {
                                    if (enabled || current != null) Icon(TranscriptIcons.Expand, null,
                                        Modifier.fillMaxSize(), tint = colors.chatTool)
                                }
                            }
                        }
                        if (selected) LaunchedEffect(Unit) { anchor.bringIntoView() }
                    }
                }
            }
        }
        // On Skiko the first placement of a Popup is transparent until its parent
        // bounds are known. Keep one empty, non-focusable anchor while visible.
        // Touch layouts create a platform window only on demand.
        val cell = active?.let(bounds::get)
        val showing = current != null && cell != null
        if (!panel.isEmpty && (showing || !touch && enabled)) {
            popup(current ?: values.keys.first(), WizardAnchor(panel, cell ?: panel, origin), showing)
        }
    }
}

/** A segment keeps its measured label and its own button hit area. */
@Composable
private fun ParameterLayout(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { controls, constraints ->
        val children = controls.map { node ->
            val preferred = node.maxIntrinsicWidth(constraints.maxHeight)
            node.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = preferred))
        }
        val width = constraints.constrainWidth(children.sumOf { it.width })
        val height = constraints.constrainHeight(children.maxOfOrNull { it.height } ?: 0)
        layout(width, height) {
            var x = 0
            children.forEach { child ->
                child.placeRelative(x, (height - child.height) / 2)
                x += child.width
            }
        }
    }
}
