@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.*

class QuoteWordSymmetryTest {
    private val reference = MessageReference("suite", "Тесты пройдены", "Агент", format = OutputKind.Text)
    private val source = "Проверка релиза\n$QuoteMarker\nОсталось проверить **Android**."

    private fun DesktopComposeUiTest.show(text: String, quotes: List<MessageReference>, scale: Int, mode: ThemeMode): AgentChatState {
        val state = AgentChatState(ChatSnapshot("ref", draft = ChatDraft(text, quotes),
            capabilities = ChatCapabilities(attachments = false)))
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f), LocalCursorBlinkEnabled provides false) {
                AuroraTheme(mode) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background).padding(start = 19.dp, top = 42.dp)
                        .wrapContentHeight(Alignment.Top, unbounded = true)) {
                        AuroraPromptComposer(state, {}, Modifier.width(408.dp))
                    }
                }
            }
        }
        onNodeWithTag("chat-input").requestFocus()
        waitForIdle()
        return state
    }

    private fun DesktopComposeUiTest.arrow(right: Boolean, mod: Key = Key.AltLeft) {
        onNodeWithTag("chat-input").performKeyInput {
            withKeyDown(mod) { withKeyDown(Key.ShiftLeft) {
                pressKey(if (right) Key.DirectionRight else Key.DirectionLeft)
            } }
        }
        waitForIdle()
    }

    @Test fun theSameWordSelectionReturnsToTheSamePixelsOnEitherSide() {
        val failures = mutableListOf<String>()
        for (scale in listOf(1,2)) for (mode in ThemeMode.entries) runDesktopComposeUiTest(456*scale,322*scale/2) {
            val state = show(source, listOf(reference), scale, mode)
            val input = onNodeWithTag("chat-input")
            val marker = source.indexOf(QuoteMarker)
            val geometry = input.fetchSemanticsNode().boundsInRoot
            val pass = System.getenv("AURORA_SYMMETRY_CAPTURE")
            val dir = pass?.let { File("build/visual-gate/ai-chat/quote/symmetry/$it/$mode-$scale").apply { mkdirs() } }
            val trace = StringBuilder("case\tanchor\tend\tquote\twidth\theight\n")
            fun capture(name: String): ByteArray {
                waitForIdle()
                val card = onNodeWithTag("quote-card", useUnmergedTree = true)
                val selected = card.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Selected]
                val range = state.draft.selection
                val box = input.fetchSemanticsNode().boundsInRoot
                assertEquals(geometry,box)
                trace.appendLine(listOf(name,range.start,range.end,selected,box.width,box.height).joinToString("\t"))
                return Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    image.encodeToData()!!.use { data ->
                        data.bytes.also { dir?.resolve("$name.png")?.writeBytes(it) }
                    }
                }
            }
            fun roundTrip(name: String, right: Boolean) {
                val initial = state.draft
                val start = capture("$name-open")
                arrow(right)
                val next = capture("$name-share")
                assertFalse(next.contentEquals(start), "Selection failed to advance")
                arrow(!right)
                val restored = capture("$name-back")
                if (initial != state.draft || !start.contentEquals(restored)) {
                    failures += "$name $scale $mode expected ${initial.selection}, got ${state.draft.selection}"
                }
                runOnIdle { state.editDraft(initial) }
            }
            repeat(4) { arrow(false) }
            assertEquals(TextRange(source.length,marker+2),state.draft.selection)
            roundTrip("text-right",false)
            runOnIdle { state.editDraft(state.draft.copy(selection=TextRange(source.length,marker))) }
            roundTrip("object-left",false)
            runOnIdle { state.editDraft(state.draft.copy(selection=TextRange(0,marker-1))) }
            roundTrip("text-left",true)
            runOnIdle { state.editDraft(state.draft.copy(selection=TextRange(0,marker+1))) }
            roundTrip("object-right",true)
            dir?.resolve("ranges.tsv")?.writeText(trace.toString())
        }
        assertTrue(failures.isEmpty(),failures.joinToString("\n"))
    }

    @Test fun reverseMovementKeepsTheAnchorAndAuthoredWhitespaceAcrossMultipleCards() =
        runDesktopComposeUiTest(500, 350) {
            val text = "до\r\n$QuoteMarker\r\n$QuoteMarker\r\n  слово дальше"
            val state = show(text, listOf(reference,reference.copy(sourceId = "other")), 1, ThemeMode.AuroraLight)
            val start = text.indexOf("слово")
            val first = text.indexOf(QuoteMarker)
            val second = text.lastIndexOf(QuoteMarker)
            val original = state.draft
            for (mod in listOf(Key.AltLeft,Key.CtrlLeft)) {
                runOnIdle { state.editDraft(original.copy(selection = TextRange(start))) }
                for ((next, expected) in listOf(false to second, false to first, true to second, true to start)) {
                    arrow(next,mod)
                    assertEquals(TextRange(start,expected),state.draft.selection)
                }
                runOnIdle { state.editDraft(original.copy(selection = TextRange(first))) }
                for ((next, expected) in listOf(true to first+1,true to second+1,false to first+1,false to first)) {
                    arrow(next,mod)
                    assertEquals(TextRange(first,expected),state.draft.selection)
                }
                assertEquals(original.text,state.draft.text)
                assertEquals(original.quotes,state.draft.quotes)
            }
        }
}
