package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.AuroraTabs
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.AuroraTextInput
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal class PreviewPanelContent(val selectedTab: Int, val selectTab: (Int) -> Unit, val reset: () -> Unit)
internal val LocalPreviewPanel = compositionLocalOf<PreviewPanelContent?> { null }

@Composable
private fun EditorHeader(panel: PreviewPanelContent) {
    val tabs = listOf(AuroraStrings.PlaygroundProperties, AuroraStrings.CodeTab)
    val widths = tabs.map { it.widestLabel() }
    val resetWidth = AuroraStrings.Reset.widestLabel() + 34.dp
    val colors = Aurora.colors
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val showLabel = maxWidth >= widths[0] + widths[1] + 44.dp + resetWidth
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            AuroraTabs(tabs.map { it.text }, panel.selectedTab, panel.selectTab,
                labelWidths = widths, compact = true)
            val reset = Modifier.testTag("preview-reset")
            if (showLabel) {
                Row(reset.width(resetWidth).hoverAction(Aurora.shapes.small, onClick = panel.reset)
                    .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                    Icon(AuroraIcons.Replay, null, Modifier.size(16.dp), tint = colors.textSecondary)
                    Text(AuroraStrings.Reset.text, color = colors.textSecondary, style = Aurora.typography.label)
                }
            } else {
                AuroraIconButton(AuroraIcons.Replay, AuroraStrings.Reset.text, panel.reset, modifier = reset)
            }
        }
    }
}

/** Keep the preview mounted through tab changes and window resizes. On compact screens
 * controls come first, so a changing preview height never displaces the state picker. */
@Composable
internal fun PreviewWorkspace(
    selector: @Composable () -> Unit,
    properties: @Composable () -> Unit,
    code: @Composable () -> String,
    preview: @Composable () -> Unit,
) {
    val panel = LocalPreviewPanel.current
    val space = Aurora.spacing
    if (panel == null) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.padding(horizontal = space.medium)) { selector() }
            preview()
        }
        return
    }
    var editorHeight by remember { mutableIntStateOf(0) }
    Layout(
        modifier = Modifier.fillMaxWidth().testTag("playground"),
        content = {
            Column(
                Modifier.fillMaxWidth().testTag("property-editor")
                    .background(Aurora.colors.navigationHover, Aurora.shapes.large)
                    .padding(horizontal = space.medium, vertical = space.large),
                verticalArrangement = Arrangement.spacedBy(space.medium),
            ) {
                EditorHeader(panel)
                selector()
                if (panel.selectedTab == 0) {
                    // A state may add or remove property rows. Resize only this
                    // section so the picker and tab controls stay anchored.
                    Column(Modifier.fillMaxWidth().smoothContentSize().onSizeChanged { editorHeight = it.height },
                        verticalArrangement = Arrangement.spacedBy(space.medium)) {
                        properties()
                    }
                } else {
                    val height = with(LocalDensity.current) { editorHeight.toDp() }.coerceAtLeast(120.dp)
                    ComponentCode(code(), Modifier.height(height))
                }
            }
            Box(propagateMinConstraints = true) { preview() }
        },
    ) { children, bounds ->
        val width = bounds.maxWidth
        val wide = width >= 728.dp.roundToPx()
        val gap = if (wide) space.extraLarge.roundToPx() else space.medium.roundToPx()
        val right = if (wide) 384.dp.roundToPx() else width
        val controls = children[0].measure(Constraints.fixedWidth(right))
        val left = if (wide) width - gap - right else width
        val canvas = children[1].measure(Constraints.fixedWidth(left).copy(
            minHeight = if (wide) controls.height else 0,
        ))
        val height = if (wide) maxOf(canvas.height, controls.height) else canvas.height + gap + controls.height
        layout(width, height) {
            controls.placeRelative(if (wide) left + gap else 0, 0)
            canvas.placeRelative(0, if (wide) 0 else controls.height + gap)
        }
    }
}

/** A single column for every value. Long names wrap within the label column only. */
@Composable
internal fun PropertyRow(
    name: String,
    modifier: Modifier = Modifier,
    stateLabel: Boolean = false,
    content: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val label = if (stateLabel || maxWidth >= 160.dp) name else buildString {
                for (char in name) {
                    if (char.isUpperCase() && isNotEmpty()) append('\u200B')
                    append(char)
                }
            }
            Text(label, color = Aurora.colors.textSecondary, style = Aurora.typography.label)
        }
        Box(Modifier.width(StateSelectorWidth), contentAlignment = Alignment.CenterStart) { content() }
    }
}

@Composable
internal fun PropertyText(
    name: String, value: String, secret: Boolean = false, multiline: Boolean = false, onChange: (String) -> Unit,
) {
    val playback = LocalPlayback.current
    PropertyRow(name) {
        AuroraTextInput(
            value, { playback?.release(); onChange(it) }, label = name,
            modifier = Modifier.testTag("edit-$name")
                .then(if (multiline) Modifier.height(100.dp) else Modifier)
                .background(Aurora.colors.background, Aurora.shapes.small),
            singleLine = !multiline,
            textStyle = Aurora.typography.label,
            transformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        ) { _, editor ->
            Box(Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = Aurora.spacing.small)
                .testTag("value-text-$name"), contentAlignment = Alignment.CenterStart) { editor() }
        }
    }
}

@Composable
internal fun PropertyToggle(name: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val playback = LocalPlayback.current
    val colors = Aurora.colors
    PropertyRow(name, Modifier.alpha(if (enabled) 1f else .5f)
        .testTag("edit-$name").toggleable(checked, enabled, Role.Switch) {
            playback?.release()
            onChange(it)
        }) {
        Box(Modifier.padding(start = Aurora.spacing.small).testTag("value-switch-$name")
            .size(36.dp, 22.dp).background(if (checked) colors.primary else colors.borderStrong,
            Aurora.shapes.pill).padding(3.dp), contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(16.dp).background(if (checked) colors.onPrimary else colors.background, Aurora.shapes.pill))
        }
    }
}

@Composable
internal fun <T> PropertyChoice(name: String, selected: T, choices: List<Pair<T, String>>, onChange: (T) -> Unit) {
    val playback = LocalPlayback.current
    PropertyRow(name) {
        AuroraDropdownMenu {
            val index = choices.indexOfFirst { it.first == selected }
            AuroraDropdownMenuTrigger(
                text = choices[index].second,
                style = AuroraDropdownMenuTriggerStyle.Underlined,
                modifier = Modifier.fillMaxWidth().background(Aurora.colors.background)
                    .testTag("edit-$name").semantics { contentDescription = name },
            )
            AuroraDropdownMenuContent(Modifier.width(216.dp), align = AuroraDropdownMenuAlign.End) {
                AuroraDropdownMenuRadioGroup(index.toString(), {
                    playback?.release()
                    onChange(choices[it.toInt()].first)
                }) {
                    choices.forEachIndexed { i, (_, label) ->
                        AuroraDropdownMenuRadioItem(label, i.toString(), closeOnSelect = true,
                            modifier = Modifier.testTag("edit-$name-$i"))
                    }
                }
            }
        }
    }
}
