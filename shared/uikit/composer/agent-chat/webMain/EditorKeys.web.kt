package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.Key
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.clipboard.ClipboardEvent
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

internal actual val altBackspaceUndoes: Boolean
    get() = window.navigator.userAgent.contains("Windows", ignoreCase = true)

private fun Event.fromBackingField() =
    (target as? Element)?.classList?.contains("compose-backing-field") == true

/**
 * A native copy/cut arrives before Compose replays the corresponding keydown.
 * Handle the clipboard event once, before Foundation exports the object marker
 * and collapses the selection. Leave ordinary paste and IME input to the browser.
 */
@Composable
internal actual fun ObserveDraftKeys(focused: Boolean, clipboard: DraftClipboard, onDelete: (DraftKey) -> Boolean) {
    val dispatch by rememberUpdatedState(onDelete)
    val current by rememberUpdatedState(clipboard)
    if (!focused) return
    DisposableEffect(Unit) {
        val root = document.querySelector("compose-component")?.firstElementChild?.shadowRoot
        val apple = window.navigator.userAgent.let { "Macintosh" in it || "iPhone" in it || "iPad" in it }
        val keyDown: (Event) -> Unit = listener@{ e ->
            val keyboard = e as? KeyboardEvent ?: return@listener
            if (!keyboard.fromBackingField() || keyboard.isComposing) return@listener
            val nativeModifier = if (apple) keyboard.metaKey else keyboard.ctrlKey
            if (nativeModifier && keyboard.metaKey != keyboard.ctrlKey && !keyboard.shiftKey && !keyboard.altKey &&
                (keyboard.code == "KeyC" || keyboard.code == "KeyX")) {
                // Allow the default browser action but skip its deferred replay.
                keyboard.stopPropagation()
                return@listener
            }
            val consumed = when (keyboard.key) {
                // Enter may have no keyup. The backing field reduces a modified
                // Backspace to a single character before Compose can see it.
                "Enter" -> keyboard.repeat
                "Backspace" -> dispatch(DraftKey(Key.Backspace, keyboard.altKey, keyboard.ctrlKey,
                    keyboard.metaKey, keyboard.shiftKey))
                else -> false
            }
            if (consumed) {
                keyboard.preventDefault()
                keyboard.stopImmediatePropagation()
            }
        }
        val transfer: (Event) -> Unit = listener@{ e ->
            if (e !is ClipboardEvent || !e.fromBackingField() || !e.isTrusted || !e.cancelable) return@listener
            // Cancel Foundation's edit first. A failing write must leave the
            // selection intact even if the browser denies access synchronously.
            e.preventDefault()
            e.stopImmediatePropagation()
            current.transferSelection(cut = e.type == "cut") { clip ->
                writeTransfer(e, clip.plain, clip.html, clip.markdown)
            }
        }
        root?.addEventListener("keydown", keyDown, true)
        root?.addEventListener("copy", transfer, true)
        root?.addEventListener("cut", transfer, true)
        onDispose {
            root?.removeEventListener("keydown", keyDown, true)
            root?.removeEventListener("copy", transfer, true)
            root?.removeEventListener("cut", transfer, true)
        }
    }
}

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun writeTransfer(event: ClipboardEvent, plain: String, html: String, markdown: String): Boolean = js("""
    (function () {
        // A DOMException is not a Kotlin Exception on every web target.
        try {
            const data = event.clipboardData;
            if (!data) return false;
            data.setData("text/plain", plain);
            data.setData("text/html", html);
            data.setData("text/markdown", markdown);
            return true;
        } catch (_) {
            return false;
        }
    })()
""")
