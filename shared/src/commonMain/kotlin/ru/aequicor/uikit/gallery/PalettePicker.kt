package ru.aequicor.uikit.gallery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.popupTransition
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.tokens.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

private val AuroraPalette.label get() = when (this) {
    AuroraPalette.Classic -> S.PaletteClassic
    AuroraPalette.Monochrome -> S.PaletteMono
}

@Composable
private fun Sample(colors: AuroraColors) {
    Canvas(Modifier.size(24.dp, 14.dp)) {
        val radius = 5.dp.toPx()
        for ((i, color) in listOf(colors.brandGreen, colors.brandLapis, colors.brandViolet).withIndex()) {
            val center = Offset(radius + i * 7.dp.toPx(), size.height / 2)
            drawCircle(colors.background, radius + .8.dp.toPx(), center)
            drawCircle(color, radius, center)
        }
    }
}

@Composable
internal fun PalettePicker(compact: Boolean, select: (AuroraPalette) -> Unit) {
    val active = Aurora.palette
    val colors = Aurora.colors
    val name = S.PaletteLabel.text
    val selection = active.label.text
    val primary = remember { FocusRequester() }
    val options = remember { AuroraPalette.entries.associateWith { FocusRequester() } }
    var open by remember { mutableStateOf(false) }
    val transition = popupTransition(open, instant = Aurora.motion.normal.inWholeMilliseconds == 0L, reduceMotion = false) {}
    Box {
        Row(Modifier.width(if (compact) 32.dp else 116.dp).height(32.dp).testTag("palette-menu")
            .focusRequester(primary).semantics { contentDescription = name; stateDescription = selection }
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.DirectionDown) { open = true; true } else false
            }
            .hoverAction(Aurora.shapes.small, if (compact) colors.background else colors.surfaceInset) { open = !open }
            .padding(horizontal = if (compact) 0.dp else 8.dp),
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Sample(colors)
            if (!compact) {
                Text(if (active == AuroraPalette.Classic) "Classic" else S.PaletteMonoShort.text,
                    Modifier.weight(1f), color = colors.textPrimary, style = Aurora.typography.caption,
                    fontWeight = FontWeight.Medium)
                Icon(AuroraIcons.ChevronDown, null, Modifier.size(14.dp), tint = colors.textTertiary)
            }
        }
        if (transition.present) Popup(
            alignment = Alignment.TopStart, offset = with(androidx.compose.ui.platform.LocalDensity.current) {
                IntOffset(0, 36.dp.roundToPx())
            },
            onDismissRequest = { open = false }, properties = PopupProperties(focusable = open),
        ) {
            val shape = Aurora.shapes.medium
            Column(Modifier.padding(5.dp).width(240.dp).graphicsLayer {
                alpha = transition.alpha.value
                scaleX = transition.scale.value
                scaleY = transition.scale.value
                translationY = transition.travel.value
            }.shadow(AuroraDepth.raised, shape).background(colors.menuSurface, shape)
                .border(AuroraDepth.hairline, colors.border, shape).padding(6.dp).selectableGroup()
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
                        open = false
                        primary.requestFocus()
                        true
                    } else false
                }) {
                AuroraPalette.entries.forEach { palette ->
                    val selected = palette == active
                    val sample = when (palette) {
                        AuroraPalette.Classic -> if (colors.isDark) auroraDarkColors() else auroraLightColors()
                        AuroraPalette.Monochrome -> if (colors.isDark) auroraMonochromeDarkColors() else auroraMonochromeLightColors()
                    }
                    val interactions = remember { MutableInteractionSource() }
                    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).testTag("palette-${palette.name}")
                        .focusRequester(options.getValue(palette)).onPreviewKeyEvent {
                            if (it.type == KeyEventType.KeyDown && (it.key == Key.DirectionDown || it.key == Key.DirectionUp)) {
                                val next = if (it.key == Key.DirectionUp) -1 else 1
                                options.getValue(AuroraPalette.entries[(palette.ordinal + next).mod(options.size)]).requestFocus()
                                true
                            } else false
                        }
                        .hoverEffect(Aurora.shapes.small, interactions,
                            if (selected) colors.navigationSelected else colors.menuSurface, colors.navigationSelectedHover)
                        .auroraSelectable(selected, Aurora.shapes.small, interactions, enabled = open) {
                            open = false
                            select(palette)
                            primary.requestFocus()
                        }.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Sample(sample)
                        Text(palette.label.text, Modifier.weight(1f), color = colors.textPrimary,
                            style = Aurora.typography.label)
                        if (selected) Icon(AuroraIcons.Check, null, Modifier.size(16.dp), tint = colors.info)
                    }
                }
            }
            LaunchedEffect(open) { if (open) options.getValue(active).requestFocus() }
        }
    }
}
