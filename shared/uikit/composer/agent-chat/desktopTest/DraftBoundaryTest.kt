@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:Suppress("DEPRECATION")
package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import kotlin.test.*
import kotlinx.coroutines.CompletableDeferred
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.*

class DraftBoundaryTest {
    private class Clips : Clipboard, ClipboardManager {
        var reject = false
        var writes = 0
        var waiting: CompletableDeferred<Unit>? = null
        override val nativeClipboard = java.awt.datatransfer.Clipboard("boundary-test")
        override suspend fun getClipEntry() = getClip()
        override suspend fun setClipEntry(clipEntry: ClipEntry?) {
            writes++
            waiting?.await()
            check(!reject)
            setClip(clipEntry)
        }
        override fun getClip() = nativeClipboard.getContents(null)?.let(::ClipEntry)
        override fun setClip(clipEntry: ClipEntry?) { nativeClipboard.setContents(clipEntry?.asAwtTransferable, null) }
        override fun setText(annotatedString: AnnotatedString) = setClip(ClipEntry(StringSelection(annotatedString.text)))
        override fun getText() = nativeClipboard.getContents(null)?.let {
            AnnotatedString(it.getTransferData(DataFlavor.stringFlavor) as String)
        }
    }

    private val source = ChatDraft("A\n$QuoteMarker\nB", listOf(MessageReference("id", "один\nдва")),
        selection = TextRange(3, 2))

    private fun DesktopComposeUiTest.show(draft: ChatDraft, clips: Clips = Clips()): AgentChatState {
        val state = AgentChatState(ChatSnapshot("edges", draft = draft))
        setContent {
            CompositionLocalProvider(LocalClipboard provides clips, LocalClipboardManager provides clips) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraPromptComposer(state, { fail("Unexpected action $it") }) }
            }
        }
        onNodeWithTag("chat-input").requestFocus()
        waitForIdle()
        return state
    }

    private fun DesktopComposeUiTest.press(key: Key, first: Key? = null, second: Key? = null) {
        val modifiers = listOfNotNull(first, second)
        onNodeWithTag("chat-input").performKeyInput {
            modifiers.forEach { keyDown(it) }
            pressKey(key)
            modifiers.reversed().forEach { keyUp(it) }
        }
        waitForIdle()
    }

    @Test fun unavailableOrSlowClipboardDoesNotDeleteTheCurrentSelection() = runDesktopComposeUiTest(380, 290) {
        val clips = Clips()
        val state = show(source, clips)
        clips.reject = true
        press(Key.X, Key.CtrlLeft)
        assertEquals(source, state.draft)
        assertEquals(1, clips.writes)
        clips.reject = false
        val done = CompletableDeferred<Unit>()
        clips.waiting = done
        press(Key.X, Key.MetaLeft)
        val changed = ChatDraft("новый ввод")
        runOnIdle { state.editDraft(changed) }
        done.complete(Unit)
        waitForIdle()
        assertEquals(changed, state.draft)
        assertEquals(2, clips.writes)
    }

    @Test fun insertShortcutsExportNoObjectMarkerAndUseOnlyPlainTextForShiftPaste() =
        runDesktopComposeUiTest(520, 270) {
            val clips = Clips()
            val state = show(source, clips)
            press(Key.Insert, Key.CtrlLeft)
            assertEquals("> один\n> два", clips.getText()?.text)
            press(Key.Insert, Key.ShiftLeft)
            assertEquals("A\n> один\n> два\nB", state.draft.text)
            assertTrue(state.draft.quotes.isEmpty())
            press(Key.Z, Key.CtrlLeft)
            assertEquals(source, state.draft)
            clips.setText(AnnotatedString("**X**$QuoteMarker"))
            press(Key.V, Key.CtrlLeft, Key.ShiftLeft)
            assertEquals("A\n**X**�\nB", state.draft.text)
            assertTrue(state.draft.quotes.isEmpty())
        }

    @Test fun unusedModifierCombinationsCannotCutOrSubmitAnObject() = runDesktopComposeUiTest(480, 300) {
        val clips = Clips()
        val state = show(source, clips)
        for (key in listOf(Key.C, Key.X, Key.Y)) press(key, Key.CtrlLeft, Key.ShiftLeft)
        assertEquals(0, clips.writes)
        assertEquals(source, state.draft)
        press(Key.Enter, Key.AltLeft, Key.CtrlLeft)
        assertEquals(source, state.draft)
    }

    @Test fun pageMovementUsesTheEditorViewportAndKeepsAnAnchor() = runDesktopComposeUiTest(390, 402) {
        val text = (1..32).joinToString("\n") { if (it == 8) "$QuoteMarker" else "строка $it" }
        val state = show(source.copy(text = text, selection = TextRange(0)))
        press(Key.PageDown, Key.ShiftLeft)
        val first = state.draft.selection
        assertEquals(0, first.start)
        assertTrue(first.end in 1 until text.length / 2)
        press(Key.PageDown, Key.ShiftLeft)
        val second = state.draft.selection
        assertTrue(second.end > first.end)
        assertEquals(0, second.start)
        press(Key.PageUp, Key.ShiftLeft)
        assertTrue(state.draft.selection.end < second.end)
        assertEquals(0, state.draft.selection.start)
        repeat(3) { press(Key.PageUp) }
        assertEquals(TextRange(0), state.draft.selection)
        onNodeWithTag("chat-input").assertIsFocused()
    }

    @Test fun decoratedWordsAndPlainWordsFollowTheSameLeftAndRightCommands() =
        runDesktopComposeUiTest(440, 300) {
            val state = show(ChatDraft("до **план** после", selection = TextRange(0)))
            press(Key.DirectionRight, Key.AltLeft, Key.ShiftLeft)
            assertEquals(TextRange(0, 2), state.draft.selection)
            press(Key.DirectionRight, Key.AltLeft, Key.ShiftLeft)
            assertEquals(TextRange(0, 11), state.draft.selection)
            press(Key.DirectionRight, Key.AltLeft, Key.ShiftLeft)
            assertEquals(TextRange(0, 17), state.draft.selection)
            press(Key.DirectionLeft, Key.CtrlLeft)
            assertEquals(TextRange(12), state.draft.selection)
            runOnIdle { state.editDraft(ChatDraft("אב גד\n$QuoteMarker", source.quotes, selection = TextRange(0))) }
            press(Key.DirectionLeft, Key.AltLeft)
            assertEquals(TextRange(2), state.draft.selection)
            press(Key.DirectionRight, Key.AltLeft, Key.ShiftLeft)
            assertEquals(TextRange(2, 0), state.draft.selection)
        }

    @Test fun ordinaryAndComposedCharactersAreDeletedAsUnits() = runDesktopComposeUiTest(510, 320) {
        val state = show(source)
        for (char in listOf("ё", "😀", "👍🏽", "е́", "👩‍💻", "\r\n", "🇵🇹")) {
            val initial = ChatDraft("а${char}б", selection = TextRange(1 + char.length))
            runOnIdle { state.editDraft(initial) }
            press(Key.Backspace)
            assertEquals("аб", state.draft.text, "Backspace split $char")
            press(Key.Z, Key.CtrlLeft)
            assertEquals(initial, state.draft)
            runOnIdle { state.editDraft(initial.copy(selection = TextRange(1))) }
            press(Key.Delete)
            assertEquals("аб", state.draft.text, "Delete split $char")
        }
    }
}
