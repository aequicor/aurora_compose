@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.ui.platform.Clipboard
import kotlinx.coroutines.CompletableDeferred

internal actual suspend fun writeMessageClip(clipboard: Clipboard, value: MessageClip) {
    val result = CompletableDeferred<Boolean>()
    val done: (Boolean) -> Unit = { result.complete(it) }
    when (value) {
        is MessageClip.Source -> copyFormats(value.text, null, null, done)
        is MessageClip.Formatted -> copyFormats(value.plain, value.markdown, value.html, done)
    }
    check(result.await())
}

private fun copyFormats(plain: String, markdown: String?, html: String?, done: (Boolean) -> Unit): Unit = js("""
    (function () {
        const api = navigator.clipboard;
        const textOnly = function () {
            if (!api || !api.writeText) return done(false);
            api.writeText(plain).then(function () { done(true); }, function () { done(false); });
        };
        if (html == null || !api || !api.write || typeof ClipboardItem === "undefined") return textOnly();
        try {
            const formats = {
                "text/plain": new Blob([plain], {type:"text/plain"}),
                "text/html": new Blob([html], {type:"text/html"})
            };
            if (ClipboardItem.supports && ClipboardItem.supports("web text/markdown")) {
                formats["web text/markdown"] = new Blob([markdown], {type:"text/markdown"});
            }
            api.write([new ClipboardItem(formats)]).then(function () { done(true); }, textOnly);
        } catch (error) { textOnly(); }
    })()
""")
