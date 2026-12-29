package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.CopyButton
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

// Only style the snippet. Wrapping and highlighting must leave the copied text intact.
private val kotlinTokens = Regex("""//[^\n]*|"(?:\\.|[^"\\])*"|\b(?:val|var|by|if|else|true|false|null|return|fun|[A-Z]\w*)\b""")

@Composable
internal fun highlightedKotlin(code: String): androidx.compose.ui.text.AnnotatedString {
    val colors = Aurora.colors
    return remember(code, colors) {
        buildAnnotatedString {
            append(code)
            for (match in kotlinTokens.findAll(code)) {
                val ink = when (match.value.first()) {
                    '/' -> colors.textTertiary
                    '"' -> colors.success
                    in 'A'..'Z' -> colors.info
                    else -> colors.primary
                }
                addStyle(SpanStyle(color = ink), match.range.first, match.range.last + 1)
            }
        }
    }
}

@Composable
internal fun ComponentCode(code: String, modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val highlighted = highlightedKotlin(code)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AuroraIcons.Code, null, Modifier.size(20.dp), tint = colors.primary)
            Text(AuroraStrings.Kotlin.text, Modifier.weight(1f).padding(start = 8.dp),
                style = Aurora.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
            CopyButton(code)
        }
        val scroll = rememberScrollState()
        SelectionContainer(Modifier.fillMaxWidth().weight(1f).background(colors.background, Aurora.shapes.small)
            .drawWithContent {
                drawContent()
                if (scroll.maxValue > 0 && scroll.maxValue != Int.MAX_VALUE) {
                    val inset = 4.dp.toPx()
                    val track = size.height - 2 * inset
                    val thumb = (track * size.height / (size.height + scroll.maxValue))
                        .coerceAtLeast(16.dp.toPx()).coerceAtMost(track)
                    val y = inset + (track - thumb) * scroll.value / scroll.maxValue
                    drawRoundRect(colors.textTertiary.copy(alpha = .55f),
                        Offset(size.width - inset - 3.dp.toPx(), y), Size(3.dp.toPx(), thumb), CornerRadius(inset))
                }
            }
            .padding(horizontal = Aurora.spacing.medium, vertical = Aurora.spacing.small).verticalScroll(scroll)) {
            Text(highlighted, Modifier.testTag("component-code"), style = Aurora.typography.code, color = colors.textPrimary)
        }
    }
}
