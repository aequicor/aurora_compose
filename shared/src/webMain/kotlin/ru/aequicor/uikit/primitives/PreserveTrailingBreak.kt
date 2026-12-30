package ru.aequicor.uikit.primitives

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.document
import org.w3c.dom.events.Event

// Chromium can normalize a caret after the last newline to the preceding line.
// Forward this one insertion without a DOM target range so Compose uses its own
// selection. Leave IME, deletion, paste and every other cursor position alone.
@Composable
internal actual fun PreserveTrailingBreak() {
    DisposableEffect(Unit) {
        val root = document.querySelector("compose-component")?.firstElementChild?.shadowRoot
        val listener: (Event) -> Unit = { useEditorSelectionAfterBreak(it) }
        root?.addEventListener("beforeinput", listener, true)
        onDispose { root?.removeEventListener("beforeinput", listener, true) }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun useEditorSelectionAfterBreak(event: Event): Unit = js("""
    {
        const field = event.target;
        if (!event.isTrusted || !event.cancelable || event.isComposing ||
            event.inputType !== "insertText" || !event.data ||
            !event.getTargetRanges || !field.matches("div.compose-backing-field")) return;
        const range = event.getTargetRanges()[0];
        if (!range || !range.collapsed || range.startContainer !== field.firstChild ||
            range.startOffset !== field.textContent.length - 1 ||
            !field.textContent.endsWith("\n")) return;
        event.preventDefault();
        event.stopPropagation();
        field.dispatchEvent(new InputEvent("beforeinput", {
            inputType: "insertText", data: event.data, bubbles: true, cancelable: true
        }));
    }
""")
