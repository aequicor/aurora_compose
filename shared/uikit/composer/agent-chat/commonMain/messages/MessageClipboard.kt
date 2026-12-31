@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.primitives.markdown.MarkdownInk
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** Keep the displayed text separate from the Markdown passed back to a capable editor. */
internal data class MessageClip(val plain: String, val markdown: String, val html: String)

internal expect suspend fun writeMessageClip(clipboard: Clipboard, value: MessageClip)

internal suspend fun ChatUi.copyFormatted(
    clipboard: Clipboard,
    ink: MarkdownInk,
    markdown: String,
    plain: String?,
): Boolean = try {
    val styled = streamMarkup(markdown, ink) { }
    writeMessageClip(clipboard, MessageClip(plain ?: styled.text, markdown, styled.clipboardHtml()))
    true
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    notice = S.ChatClipboardFailed
    false
}

@Composable
internal fun rememberMessageCopy(ui: ChatUi, onSuccess: (() -> Unit)? = null): (String, String?) -> Unit {
    val feedback by rememberUpdatedState(onSuccess)
    val clipboard = LocalClipboard.current
    val ink = markdownInk()
    return remember(ui, clipboard, ink) {
        { markdown, plain ->
            ui.scope.launch(start = CoroutineStart.UNDISPATCHED) {
                if (ui.copyFormatted(clipboard, ink, markdown, plain)) {
                    feedback?.invoke() ?: run { ui.notice = S.ChatCopied }
                }
            }
        }
    }
}

private fun String.escaped() = replace("&", "&amp;").replace("<", "&lt;")
    .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")

private val allowedLinks = setOf("http", "https", "mailto")

/** Emit only text and known formatting. A model's raw HTML is never put on the clipboard as markup. */
internal fun AnnotatedString.clipboardHtml(): String {
    val links = getLinkAnnotations(0, length)
    val stops = buildSet {
        add(0)
        add(length)
        spanStyles.forEach { add(it.start); add(it.end) }
        links.forEach { add(it.start); add(it.end) }
    }.sorted()
    return buildString {
        append("<div style=\"white-space:pre-wrap\">")
        for ((a,b) in stops.zipWithNext()) {
            val styles = spanStyles.filter { it.start <= a && it.end >= b }.map { it.item }
            var part = text.substring(a,b).escaped()
            if (styles.any { it.fontFamily != null }) part = "<code>$part</code>"
            if (styles.any { it.fontStyle == FontStyle.Italic }) part = "<em>$part</em>"
            if (styles.any { (it.fontWeight?.weight ?: 0) >= FontWeight.SemiBold.weight }) part = "<strong>$part</strong>"
            if (styles.any { it.textDecoration == TextDecoration.LineThrough }) part = "<s>$part</s>"
            val link = links.firstOrNull { it.start <= a && it.end >= b }?.item
            val url = when (link) {
                is LinkAnnotation.Url -> link.url
                is LinkAnnotation.Clickable -> link.tag
                else -> null
            }
            if (url != null && ':' in url && url.substringBefore(':').lowercase() in allowedLinks) {
                part = "<a href=\"${url.escaped()}\">$part</a>"
            }
            append(part)
        }
        append("</div>")
    }
}
