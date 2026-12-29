package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.RevealDetails
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun KeyProperties(spec: Specification) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    Column(Modifier.fillMaxWidth().testTag("component-properties")) {
        Text(AuroraStrings.KeyProperties.text, Modifier.semantics { heading() }.padding(bottom = space.small),
            style = Aurora.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        ParameterTable(spec.overviewProperties, "property")
        // Keep incompatible signatures separate (e.g. the trigger's outlined and style overloads).
        val groups = remember(spec) { (spec.overloads + spec.parts).groupBy { it.name } }
        for ((name, signatures) in groups) key(name) {
            var open by remember { mutableStateOf(false) }
            val state = if (open) AuroraStrings.Expanded.text else AuroraStrings.Collapsed.text
            Row(
                Modifier.fillMaxWidth().testTag("parameters-$name").semantics { stateDescription = state }
                    .hoverAction(Aurora.shapes.small) { open = !open }
                    .padding(vertical = space.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space.small),
            ) {
                Icon(if (open) AuroraIcons.ChevronDown else AuroraIcons.ChevronRight,
                    null, Modifier.size(16.dp), tint = colors.textSecondary)
                Text(name, style = Aurora.typography.code, color = colors.primary)
            }
            RevealDetails(open) {
                Column(verticalArrangement = Arrangement.spacedBy(space.large)) {
                    for ((index, signature) in signatures.withIndex()) {
                        ParameterTable(signature.parameters, "$name-$index")
                    }
                }
            }
            Rule()
        }
    }
}

@Composable
private fun Rule() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Aurora.colors.border))
}

@Composable
private fun ParameterTable(parameters: List<ApiParameter>, tag: String) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    val type = Aurora.typography
    val header = type.label.copy(fontWeight = FontWeight.Medium)
    BoxWithConstraints(Modifier.fillMaxWidth().smoothContentSize()) {
        val wide = maxWidth >= 760.dp
        val half = (maxWidth * .22f).coerceAtMost(208.dp)
        val name = Modifier.width(176.dp).padding(end = space.large)
        val meta = Modifier.width(half).padding(start = space.large)
        Column {
            if (wide) {
                Row(Modifier.fillMaxWidth().padding(vertical = space.small)) {
                    Text(AuroraStrings.ParameterColumn.text, name, style = header)
                    Text(AuroraStrings.ParameterPurpose.text, Modifier.weight(1f), style = header)
                    Text(AuroraStrings.TypeColumn.text, meta, style = header)
                    Text(AuroraStrings.DefaultColumn.text, meta, style = header)
                }
            }
            Rule()
            for (parameter in parameters) {
                val row = Modifier.fillMaxWidth().padding(vertical = space.medium)
                val pair = Modifier.testTag("$tag-${parameter.name}").semantics(mergeDescendants = true) {}
                val default = parameter.defaultValue ?: AuroraStrings.RequiredArgument.text
                val defaultStyle = if (parameter.defaultValue == null) type.detail else type.code
                if (wide) {
                    Row(row) {
                        Row(pair.weight(1f).alignByBaseline()) {
                            Text(parameter.name, name.alignByBaseline(), style = type.code, color = colors.primary)
                            Text(parameter.description.text, Modifier.weight(1f).alignByBaseline(),
                                style = type.detail, color = colors.textSecondary)
                        }
                        Text(parameter.type, meta.alignByBaseline(), style = type.code, color = colors.textSecondary)
                        Text(default, meta.alignByBaseline(), style = defaultStyle, color = colors.textSecondary)
                    }
                } else {
                    Column(row, verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                        Column(pair, verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                            Text(parameter.name, style = type.code, color = colors.primary)
                            Text(parameter.description.text, style = type.detail, color = colors.textSecondary)
                        }
                        Text("${AuroraStrings.TypeColumn.text} · ${parameter.type}",
                            style = type.code, color = colors.textSecondary)
                        Text(if (parameter.defaultValue == null) default else "${AuroraStrings.DefaultColumn.text} · $default",
                            style = defaultStyle, color = colors.textSecondary)
                    }
                }
                Rule()
            }
        }
    }
}
