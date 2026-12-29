package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.gallery.highlightedKotlin
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun CodeBlock(
    code: String,
    modifier: Modifier = Modifier,
    language: String = AuroraStrings.Kotlin.text,
    maxLines: Int = Int.MAX_VALUE,
    highlightKotlin: Boolean = false,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val frameShape = shapes.rounded(24.dp)
    val contentShape = shapes.rounded(16.dp)
    val frameColor = if (colors.isDark) colors.surfaceContainer else colors.surfaceInset
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(frameColor, frameShape)
            .padding(8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background, contentShape)
                .clip(contentShape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = language,
                    style = Aurora.typography.titleSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                CopyButton(code)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border),
            )
            val style = Aurora.typography.code
            val viewport = if (maxLines == Int.MAX_VALUE) Modifier else {
                val height = with(LocalDensity.current) { style.lineHeight.toDp() * maxLines }
                Modifier.heightIn(max = height).verticalScroll(rememberScrollState())
            }
            Text(
                text = if (highlightKotlin) highlightedKotlin(code.trimIndent()) else AnnotatedString(code.trimIndent()),
                style = style,
                color = colors.textPrimary,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .then(viewport),
            )
        }
    }
}

@Composable
internal fun CopyButton(text: String, label: String = AuroraStrings.Copy.text) {
    val clipboard = LocalClipboardManager.current
    var isCopied by remember(text) { mutableStateOf(false) }
    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(1500)
            isCopied = false
        }
    }
    AuroraIconButton(
        icon = if (isCopied) AuroraIcons.Check else AuroraIcons.Copy,
        contentDescription = label,
        onClick = {
            clipboard.setText(AnnotatedString(text))
            isCopied = true
        },
        shape = Aurora.shapes.pill,
    )
}
