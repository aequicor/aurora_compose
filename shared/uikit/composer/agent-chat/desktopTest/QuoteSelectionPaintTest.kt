@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.*

class QuoteSelectionPaintTest {
    @Test fun everyArrowHasOneStableVisibleStopIncludingSeparatorsAndHiddenMarkup() {
        val text = "**ABC**\n$QuoteMarker\n`DEF`"
        val stops = listOf(0, 3, 4, 7, 8, 9, 10, 12, 13, 15)
        val dir = System.getenv("AURORA_QUOTE_CAPTURE")?.let {
            File("build/visual-gate/ai-chat/quote/$it/selection").apply { mkdirs() }
        }
        for (width in listOf(320, 720)) for (mode in ThemeMode.entries) {
            runDesktopComposeUiTest(width, 300) {
                val quote = MessageReference("source", "План `UI`")
                val initial = ChatDraft(text, listOf(quote), selection = TextRange(0))
                val state = AgentChatState(ChatSnapshot("paint", draft = initial))
                setContent {
                    CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                        AuroraTheme(mode) { AuroraPromptComposer(state, {}) }
                    }
                }
                val input = onNodeWithTag("chat-input").requestFocus()
                val card = onNodeWithTag("quote-card", useUnmergedTree = true)
                val anchor = card.fetchSemanticsNode().boundsInRoot
                val editor = input.fetchSemanticsNode().boundsInRoot
                fun frame(label: String, end: Int): ByteArray {
                    waitForIdle()
                    assertEquals(TextRange(0, end), state.draft.selection, label)
                    assertEquals(anchor, card.fetchSemanticsNode().boundsInRoot, label)
                    assertEquals(editor, input.fetchSemanticsNode().boundsInRoot, label)
                    val layouts = mutableListOf<TextLayoutResult>()
                    input.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
                    val measured = layouts.single()
                    val displayed = measured.layoutInput.text.text
                    assertTrue(displayed.startsWith("ABC") && displayed.endsWith("DEF"), "$label • $displayed")
                    val image = captureToImage()
                    if (end == text.length) {
                        val map = image.toPixelMap()
                        val selected = map[editor.left.toInt()+1, editor.top.toInt()+1]
                        assertEquals(selected, map[anchor.right.toInt()-55, anchor.center.y.toInt()])
                        assertEquals(selected, map[editor.left.toInt()+1, editor.bottom.toInt()-2])
                        // Both the native field and the quoted inline code keep their typeface
                        // while the opaque per-span background yields to the one highlight.
                        val code = onNodeWithText("План UI", useUnmergedTree = true)
                        val refs = mutableListOf<TextLayoutResult>()
                        code.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(refs)) }
                        for (layout in listOf(measured, refs.single())) {
                            assertTrue(layout.layoutInput.text.spanStyles.none {
                                it.item.background != androidx.compose.ui.graphics.Color.Unspecified
                            }, "An inline code fill covers the selection")
                        }
                        assertNotEquals(selected, map[editor.right.toInt()-2, editor.top.toInt()+1])
                    }
                    return Image.makeFromBitmap(image.asSkiaBitmap()).use { bitmap ->
                        bitmap.encodeToData()!!.use { data ->
                            data.bytes.also { dir?.resolve("$width-$mode-$label.png")?.writeBytes(it) }
                        }
                    }
                }
                val images = mutableMapOf<Int, ByteArray>()
                images[0] = frame("initial", 0)
                input.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.A) } }
                images[text.length] = frame("all", text.length)
                for (end in stops.reversed().drop(1)) {
                    input.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionLeft) } }
                    val next = frame("left-$end", end)
                    assertTrue(images.none { it.key != end && it.value.contentEquals(next) }, "No visual change at $end")
                    images[end] = next
                }
                for (end in stops.drop(1)) {
                    input.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionRight) } }
                    assertContentEquals(images[end], frame("right-$end", end), "Direction-dependent selection $end")
                }
                assertEquals(initial.text, state.draft.text)
                assertEquals(initial.quotes, state.draft.quotes)
            }
        }
    }
}
