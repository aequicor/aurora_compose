package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun CodeBlock(
    code: String,
    modifier: Modifier = Modifier,
    language: String = "Kotlin",
    maxLines: Int = Int.MAX_VALUE,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val clipboard = LocalClipboardManager.current
    var isCopied by remember { mutableStateOf(false) }
    val frameShape = shapes.rounded(24.dp)
    val contentShape = shapes.rounded(16.dp)
    val frameColor = if (colors.isDark) colors.surfaceContainer else colors.surfaceInset
    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(1500)
            isCopied = false
        }
    }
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
                    style = Aurora.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                AuroraIconButton(
                    icon = if (isCopied) AuroraIcons.Check else AuroraIcons.Copy,
                    contentDescription = AuroraStrings.Copy.text,
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        isCopied = true
                    },
                    shape = shapes.pill,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border),
            )
            Text(
                text = code.trimIndent(),
                maxLines = maxLines,
                style = Aurora.typography.code,
                color = colors.textPrimary,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
    }
}
