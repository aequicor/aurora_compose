package ru.aequicor.uikit.components.text_fields.outlined

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.document
import org.w3c.dom.events.Event

@Composable
internal actual fun PasswordInputSession(content: @Composable () -> Unit) {
    InterceptPlatformTextInput(passwordInput, content)
}

// Compose Web mirrors the editor into a second, focused contenteditable. Its
// selection uses UTF-16 offsets, so keep one bullet per code unit. The real
// editor still receives all edit commands, including IME and selection changes.
@OptIn(ExperimentalComposeUiApi::class)
private val passwordInput = PlatformTextInputInterceptor { request, next ->
    val mirror = object : PlatformTextInputMethodRequest by request {
        override val value: () -> TextFieldValue = {
            val current = request.value()
            current.copy(text = "•".repeat(current.text.length))
        }
    }
    val root = document.activeElement?.shadowRoot ?: document
    val protect: (Event) -> Unit = ::protectNativeEditor
    val events = listOf("focus", "beforeinput", "input", "compositionend")
    for (type in events) root.addEventListener(type, protect, true)
    try {
        next.startInputMethod(mirror)
    } finally {
        for (type in events) root.removeEventListener(type, protect, true)
    }
}

// Native edits happen before the next Compose frame. A same-length replacement
// does not change the masked snapshot, so the DOM would retain the inserted text.
// Let the IME finish its composition before touching its text node.
@OptIn(ExperimentalWasmJsInterop::class)
private fun protectNativeEditor(event: Event): Unit = js("""
    {
        const editor = event.composedPath()[0];
        if (!editor.matches || !editor.matches('.compose-backing-field[inputmode="password"]')) return;
        if (event.type === "focus" || event.type === "beforeinput") {
            editor.style.setProperty("-webkit-text-security", "disc");
            editor.setAttribute("autocorrect", "off");
            return;
        }
        if (event.isComposing) return;
        const node = editor.firstChild;
        if (!node || node.nodeType !== 3 || !/[^•]/.test(node.data)) return;
        const root = editor.getRootNode();
        const selection = root.getSelection ? root.getSelection() : window.getSelection();
        const range = selection && selection.getComposedRanges &&
            selection.getComposedRanges({shadowRoots: [root]})[0];
        const caret = range && range.endContainer === node ? range.endOffset :
            selection && selection.focusNode === node ? selection.focusOffset : node.length;
        node.data = "•".repeat(node.length);
        if (selection) selection.collapse(node, caret);
    }
""")
