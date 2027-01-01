@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.gallery.templates.NavigationShellTemplate
import ru.aequicor.uikit.theme.*

class EditorFormattingTest {
    private fun DesktopComposeUiTest.show(state: AgentChatState, withFeed: Boolean = false) {
        setContent {
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    if (withFeed) AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                    else AuroraPromptComposer(state, {})
                }
            }
        }
        onNodeWithTag("chat-input").requestFocus()
        waitForIdle()
    }

    private fun DesktopComposeUiTest.shortcut(key: Key, modifier: Key = Key.MetaLeft, shift: Boolean = false) {
        onNodeWithTag("chat-input").performKeyInput {
            withKeyDown(modifier) {
                if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key)
            }
        }
        waitForIdle()
    }

    @Test fun formattingCommandsAndUndoPreserveTheSourceAndSelectionDirection() =
        runDesktopComposeUiTest(600, 280) {
            val original = ChatDraft("до план после", selection = TextRange(7, 3))
            val state = AgentChatState(ChatSnapshot("edit", draft = original))
            show(state)
            for (modifier in listOf(Key.MetaLeft, Key.CtrlLeft)) {
                for ((key, expected) in listOf(
                    Key.B to "**план**", Key.I to "*план*", Key.U to "<u>план</u>",
                    Key.Grave to "`план`", Key.X to "~~план~~",
                )) {
                    shortcut(key, modifier, shift = key == Key.X)
                    val styled = state.draft
                    assertEquals("до $expected после", styled.text)
                    assertTrue(styled.selection.reversed)
                    assertEquals("план", styled.text.substring(styled.selection.min, styled.selection.max))
                    shortcut(Key.Z, modifier)
                    assertEquals(original, state.draft)
                    shortcut(Key.Z, modifier, shift = true)
                    assertEquals(styled, state.draft)
                    shortcut(key, modifier, shift = key == Key.X)
                    assertEquals(original, state.draft)
                }
            }
        }

    @Test fun initialFormattingStylesNewInputAndALinkSelectsItsAddress() = runDesktopComposeUiTest(520, 270) {
        val state = AgentChatState("typing")
        show(state)
        val editor = onNodeWithTag("chat-input")
        shortcut(Key.B)
        onNodeWithTag("chat-send").assertIsNotEnabled()
        editor.performTextInput("Сборка")
        waitForIdle()
        assertEquals("**Сборка**", state.draft.text)
        shortcut(Key.B)
        editor.performTextInput(" и тесты")
        waitForIdle()
        assertEquals("**Сборка** и тесты", state.draft.text)
        val text = state.draft.text
        runOnIdle { state.editDraft(state.draft.copy(selection = TextRange(text.indexOf("тесты"), text.length))) }
        shortcut(Key.K)
        val link = state.draft
        assertEquals("https://", link.text.substring(link.selection.min, link.selection.max))
        editor.performTextInput("https://example.org")
        waitForIdle()
        assertEquals("**Сборка** и [тесты](https://example.org)", state.draft.text)
        shortcut(Key.Z)
        assertEquals(link, state.draft)
    }

    @Test fun textAndQuotesStaySeparateWhenFormattingEverything() = runDesktopComposeUiTest(480, 300) {
        val quote = MessageReference("s", "Ответ агента")
        val original = ChatDraft("раз\n$QuoteMarker\nдва", listOf(quote))
        val state = AgentChatState(ChatSnapshot("ref", draft = original))
        show(state)
        shortcut(Key.A)
        val selected = state.draft
        shortcut(Key.B)
        assertEquals("**раз**\n$QuoteMarker\n**два**", state.draft.text)
        assertEquals(listOf(quote), state.draft.quotes)
        onNodeWithTag("quote-card").assertIsSelected()
        shortcut(Key.Z)
        assertEquals(selected, state.draft)
        shortcut(Key.X, shift = true)
        assertEquals("~~раз~~\n$QuoteMarker\n~~два~~", state.draft.text)
        shortcut(Key.Z)
        shortcut(Key.Seven, shift = true)
        assertEquals("1. раз\n$QuoteMarker\n2. два", state.draft.text)
        shortcut(Key.Z)
        shortcut(Key.L, shift = true)
        assertEquals("- раз\n$QuoteMarker\n- два", state.draft.text)
        shortcut(Key.RightBracket)
        assertEquals("  - раз\n$QuoteMarker\n  - два", state.draft.text)
        shortcut(Key.LeftBracket)
        assertEquals("- раз\n$QuoteMarker\n- два", state.draft.text)
        shortcut(Key.Z)
        shortcut(Key.Z)
        shortcut(Key.Z)
        assertEquals(selected, state.draft)
    }

    @Test fun formattingMenuShowsCompleteRowsAndReturnsToTheSameSelection() =
        runDesktopComposeUiTest(800, 660) {
            val settings = ChatSettings(ChatConfiguration("test", "model"),
                listOf(ChatEngine("test", "Test", listOf(ChatModel("model", "Model")))))
            val draft = ChatDraft("до план после", selection = TextRange(7, 3))
            val state = AgentChatState(ChatSnapshot("menu", draft = draft, settings = settings))
            show(state, withFeed = true)
            onNodeWithTag("chat-format").performMouseInput { click() }
            val panel = onNodeWithTag("chat-action-menu")
            fun checkFrame(label: String, first: String, last: String) {
                mainClock.advanceTimeBy(660)
                waitForIdle()
                chatCapture("format-$label")
                val box = panel.fetchSemanticsNode().boundsInWindow
                val top = onNodeWithText(first).fetchSemanticsNode().boundsInWindow
                val bottom = onNodeWithText(last).fetchSemanticsNode().boundsInWindow
                assertEquals(328f, box.height)
                assertEquals(4f, top.top - box.top, 1f)
                assertEquals(4f, box.bottom - bottom.bottom, 1f)
                assertEquals(32f, top.height, 1f)
                assertEquals(32f, bottom.height, 1f)
                assertEquals(draft, state.draft)
            }
            checkFrame("top", "Полужирный", "Цитата Markdown")
            panel.performKeyInput { pressKey(Key.MoveEnd) }
            checkFrame("bottom", "Цитата Markdown", "Повторить правку")
            panel.performKeyInput { pressKey(Key.MoveHome) }
            checkFrame("return", "Полужирный", "Цитата Markdown")
            panel.performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            panel.assertDoesNotExist()
            assertEquals(draft, state.draft)
        }

    @Test fun keyboardAndMenuEditTheSameSelectedWordAndKeepInputFocus() = runDesktopComposeUiTest(800, 660) {
        val settings = ChatSettings(ChatConfiguration("test","model"),
            listOf(ChatEngine("test","Test",listOf(ChatModel("model","Model")))))
        val draft = ChatDraft("до план после", selection = TextRange(3,7))
        val state = AgentChatState(ChatSnapshot("menu", draft = draft, settings = settings))
        show(state, withFeed = true)
        shortcut(Key.B)
        val keyboard = state.draft
        assertEquals("до **план** после", keyboard.text)
        shortcut(Key.Z)
        assertEquals(draft, state.draft)
        onNodeWithTag("chat-format").performMouseInput { click() }
        waitForIdle()
        chatCapture("format-menu")
        assertEquals(draft.selection, state.draft.selection, "The range disappeared on popup open")
        onNodeWithText("Полужирный").performMouseInput { click() }
        waitForIdle()
        assertEquals(keyboard, state.draft)
        onNodeWithTag("chat-input").assertIsFocused()
        chatCapture("format-bold")
    }

    @Test fun focusedEditorHasPriorityOverTheGalleryShortcut() = runDesktopComposeUiTest(1180, 660) {
        val state = AgentChatState(ChatSnapshot("focus", draft = ChatDraft("Лог", selection = TextRange(0,3))))
        var railChanges = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                NavigationShellTemplate(false, {}, sidebar = {}, topBar = {}, onRailChange = { railChanges++ }) {
                    AuroraPromptComposer(state, {})
                }
            }
        }
        val editor = onNodeWithTag("chat-input").requestFocus()
        for (modifier in listOf(Key.CtrlLeft, Key.MetaLeft)) {
            shortcut(Key.B, modifier)
            assertEquals(0, railChanges)
            assertEquals("**Лог**", state.draft.text)
            val lines = mutableListOf<TextLayoutResult>()
            editor.assertIsFocused().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(lines) }
            val field = lines.single().layoutInput.text
            assertEquals("Лог", field.text)
            assertTrue(field.spanStyles.any { it.item.fontWeight == FontWeight.SemiBold })
            shortcut(Key.B, modifier)
        }
    }

    @Test fun deleteWithinAFormattedWordKeepsTheOtherMarkersAndUrl() = runDesktopComposeUiTest(640, 306) {
        val state = AgentChatState("delete")
        show(state)
        val windows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
        for ((draft, key, result) in listOf(
            Triple(ChatDraft("**план**", selection = TextRange(6)), Key.Backspace, "****"),
            Triple(ChatDraft("**план**", selection = TextRange(2)), Key.Delete, "****"),
            Triple(ChatDraft("[две вещи](https://example.org)"), Key.Backspace, "[две ](https://example.org)"),
            Triple(ChatDraft("раз\r\nдва", selection = TextRange(3)), Key.Delete, "раздва"),
            Triple(ChatDraft("до\n$QuoteMarker\nпосле", listOf(MessageReference("s","A")), selection=TextRange(2)),
                Key.Delete, "до\n$QuoteMarker\nпосле"),
        )) {
            runOnIdle { state.editDraft(draft) }
            shortcut(key, if (windows && key == Key.Backspace) Key.CtrlLeft else Key.AltLeft)
            assertEquals(result, state.draft.text)
            if (draft.text != result) {
                shortcut(Key.Z)
                assertEquals(draft, state.draft)
            }
        }
    }
}
