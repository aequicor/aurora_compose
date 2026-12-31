package ru.aequicor.uikit.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import ru.aequicor.uikit.theme.Aurora

@Composable
private fun TextStyle.resolved(): TextStyle =
    if (color.isSpecified || brush != null) this else copy(color = Aurora.colors.textPrimary)

/** Ordinary labels keep the fast String path. A color producer can change at draw time. */
@Composable
fun AuroraText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Aurora.typography.body,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    color: ColorProducer? = null,
    autoSize: TextAutoSize? = null,
) {
    BasicText(text, modifier, style.resolved(), onTextLayout, overflow, softWrap, maxLines, minLines, color, autoSize)
}

/** Keep inline links, span annotations and selection semantics intact. */
@Composable
fun AuroraText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Aurora.typography.body,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    color: ColorProducer? = null,
    autoSize: TextAutoSize? = null,
) {
    BasicText(text, modifier, style.resolved(), onTextLayout, overflow, softWrap, maxLines, minLines,
        inlineContent, color, autoSize)
}
