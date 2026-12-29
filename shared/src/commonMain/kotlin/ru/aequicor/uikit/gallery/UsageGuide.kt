package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.CopyButton
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.RevealDetails
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun UsageGuide(topics: List<UsageTopic>) {
    val space = Aurora.spacing
    val colors = Aurora.colors
    val codeStyle = Aurora.typography.code.toSpanStyle().copy(color = colors.primary)
    for ((index, topic) in topics.withIndex()) key(topic) {
        val body = topic.body.text
        val paragraph = remember(body, codeStyle) {
            buildAnnotatedString {
                body.split('`').forEachIndexed { part, text ->
                    if (part % 2 == 1) withStyle(codeStyle) { append(text) } else append(text)
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = space.extraLarge).testTag("usage-$index")) {
            Text(topic.title.text, Modifier.semantics { heading() },
                style = Aurora.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary)
            Text(paragraph, Modifier.fillMaxWidth().padding(top = space.small).smoothContentSize(),
                style = Aurora.typography.body, color = colors.textSecondary)
            Spacer(Modifier.height(space.medium))
            ExamplePanel(topic, index)
        }
    }
}

/** Only reset the local preview. Toggling the source keeps the example mounted. */
@Composable
private fun ExamplePanel(topic: UsageTopic, index: Int) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    var revision by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    val title = topic.title.text
    val values = remember(revision) { UsageValues() }
    Column(Modifier.fillMaxWidth().background(colors.navigationHover, Aurora.shapes.large)) {
        Box(
            Modifier.fillMaxWidth().testTag("usage-preview-$index").smoothContentSize(Alignment.TopCenter)
                .heightIn(min = 88.dp).padding(horizontal = space.large, vertical = space.extraLarge),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalUsageValues provides values,
                LocalContentColor provides colors.textPrimary,
                LocalTextStyle provides Aurora.typography.body,
            ) {
                key(revision) { Box(Modifier.widthIn(max = 420.dp)) { topic.example.preview() } }
            }
        }
        val source = if (open) topic.example.code(values) else null
        Column(if (open) Modifier.testTag("usage-code-$index") else Modifier) {
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = space.small, vertical = space.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val action = if (open) AuroraStrings.HideUsageCode.text else AuroraStrings.ShowUsageCode.text
                val state = if (open) AuroraStrings.Expanded.text else AuroraStrings.Collapsed.text
                Row(
                    Modifier.weight(1f, fill = false).testTag("usage-toggle-$index")
                        .semantics {
                            contentDescription = "$action · $title"
                            stateDescription = state
                        }
                        .hoverAction(Aurora.shapes.small) { open = !open }
                        .padding(space.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.small),
                ) {
                    Icon(AuroraIcons.Code, null, Modifier.size(16.dp), tint = colors.primary)
                    Text(action, Modifier.weight(1f, fill = false), style = Aurora.typography.label, color = colors.primary)
                    Icon(if (open) AuroraIcons.ChevronDown else AuroraIcons.ChevronRight,
                        null, Modifier.size(14.dp), tint = colors.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                    AuroraIconButton(AuroraIcons.Replay, "${AuroraStrings.ResetUsage.text} · $title", { revision++ },
                        modifier = Modifier.testTag("usage-reset-$index"))
                    if (source != null) CopyButton(source)
                }
            }
            RevealDetails(open) {
                val scroll = rememberScrollState()
                SelectionContainer(
                    Modifier.fillMaxWidth().padding(start = space.small, end = space.small, bottom = space.small)
                        .background(colors.background, Aurora.shapes.medium)
                        .drawWithContent {
                            drawContent()
                            if (scroll.maxValue in 1 until Int.MAX_VALUE) {
                                val inset = space.extraSmall.toPx()
                                val track = size.width - 2 * inset
                                val thumb = track * size.width / (size.width + scroll.maxValue)
                                val x = inset + (track - thumb) * scroll.value / scroll.maxValue
                                drawRoundRect(colors.textTertiary.copy(alpha = .55f),
                                    Offset(x, size.height - inset - 3.dp.toPx()),
                                    Size(thumb, 3.dp.toPx()), CornerRadius(inset))
                            }
                        }
                        .horizontalScroll(scroll).padding(space.medium),
                ) {
                    // The exit transition still needs the snippet after the copy action disappears.
                    Text(
                        highlightedKotlin(source ?: topic.example.code(values)),
                        Modifier.testTag("usage-source-$index"),
                        style = Aurora.typography.code,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}
