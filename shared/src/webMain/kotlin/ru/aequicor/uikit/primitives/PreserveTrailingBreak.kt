package ru.aequicor.uikit.primitives

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.document
import org.w3c.dom.events.Event

// Chromium can normalize the end of a range after a final newline to the
// preceding line. Preserve both insertions and Select All replacements. Let
// Compose keep the exact source range only for this one browser normalization.
@Composable
internal actual fun PreserveTrailingBreak(selectionStart: Int) {
    val start = rememberUpdatedState(selectionStart)
    DisposableEffect(Unit) {
        val root = document.querySelector("compose-component")?.firstElementChild?.shadowRoot
        val listener: (Event) -> Unit = { useEditorSelectionAfterBreak(it, start.value) }
        root?.addEventListener("beforeinput", listener, true)
        onDispose { root?.removeEventListener("beforeinput", listener, true) }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun useEditorSelectionAfterBreak(event: Event, selectionStart: Int): Unit = js("""
    {
        const field = event.target;
        if (!event.isTrusted || !event.cancelable || event.isComposing ||
            event.inputType !== "insertText" || !event.data ||
            !event.getTargetRanges || !field.matches("div.compose-backing-field")) return;
        const range = event.getTargetRanges()[0];
        if (!range || range.startContainer !== field.firstChild || range.endContainer !== field.firstChild ||
            range.endOffset !== field.textContent.length - 1 ||
            range.startOffset !== Math.min(selectionStart, range.endOffset) ||
            !field.textContent.endsWith("\n")) return;
        event.preventDefault();
        event.stopPropagation();
        field.dispatchEvent(new InputEvent("beforeinput", {
            inputType: "insertText", data: event.data, bubbles: true, cancelable: true
        }));
    }
""")
