@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import ru.aequicor.uikit.theme.*
import java.awt.datatransfer.DataFlavor
import java.io.File
import kotlin.test.*

class QuotePointerSelectionTest {
    private val text = "Проверка релиза\n$QuoteMarker\nОсталось проверить **Android**."
    private val quote = MessageReference("release", "Тесты пройдены", "Агент", format = OutputKind.Text)
    private val original = ChatDraft(text, listOf(quote), selection = TextRange(0))

    private class LocalCopy : Clipboard {
        @Suppress("OVERRIDE_DEPRECATION")
        override val nativeClipboard = java.awt.datatransfer.Clipboard("draft-gesture-test")
        var plain: String? = null
        override suspend fun getClipEntry(): ClipEntry? = null
        override suspend fun setClipEntry(clipEntry: ClipEntry?) {
            plain = clipEntry?.asAwtTransferable?.getTransferData(DataFlavor.stringFlavor) as? String
        }
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val result = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(result)) }
        return result.single()
    }

    private fun SemanticsNodeInteraction.clickPoint(point: Offset) = performMouseInput {
        advanceEventTime(650)
        moveTo(point)
        press()
        release()
    }

    private fun SemanticsNodeInteraction.begin(point: Offset, word: Boolean = false) {
        if (word) clickPoint(point)
        performMouseInput {
            advanceEventTime(if (word) 66 else 650)
            moveTo(point)
            press()
        }
    }

    private fun SemanticsNodeInteraction.shift(held: Boolean) =
        performKeyInput { if (held) keyDown(Key.ShiftLeft) else keyUp(Key.ShiftLeft) }

    private fun SemanticsNodeInteraction.ctrl(key: Key) =
        performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(key) } }

    @Test fun crossingTheReferenceInEitherDirectionPreservesSelectionAndClipboard() {
        val issues = mutableListOf<String>()
        val pass = System.getenv("AURORA_MOUSE_CAPTURE")
        for (width in listOf(264, 408)) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(width + 32, 280) {
                val state = AgentChatState(ChatSnapshot("test", draft = original,
                    capabilities = ChatCapabilities(attachments = false)))
                val actions = mutableListOf<ChatAction>()
                val clip = LocalCopy()
                setContent {
                    CompositionLocalProvider(LocalCursorBlinkEnabled provides false, LocalClipboard provides clip) {
                        AuroraTheme(theme) {
                            Box(Modifier.fillMaxSize().padding(16.dp)) {
                                AuroraPromptComposer(state, actions::add, Modifier.width(width.dp))
                            }
                        }
                    }
                }
                val field = onNodeWithTag("chat-input")
                field.requestFocus()
                waitForIdle()
                val card = onNodeWithTag("quote-card", useUnmergedTree = true)
                val box = card.fetchSemanticsNode().boundsInRoot
                val origin = field.fetchSemanticsNode().positionInRoot
                val layout = field.layout()
                val visible = layout.layoutInput.text.text
                fun stop(token: String, offset: Int) =
                    layout.getCursorRect(visible.indexOf(token).also { assertTrue(it >= 0) } + offset).center
                val a = stop("релиза", 1)
                val b = stop("Осталось", 4)
                val first = stop("Проверка", 3)
                val last = stop("проверить", 4)
                val bold = stop("Android", 3)
                val l = Offset(box.left + 18f, box.center.y) - origin
                val r = Offset(box.right - 53f, box.center.y) - origin
                val trailingIcon = Offset(box.right - 12f, box.center.y) - origin
                val dir = pass?.let { File("build/visual-gate/ai-chat/mouse/$it/$theme-$width").apply { mkdirs() } }
                val frames = mutableMapOf<String, ByteArray>()
                val log = StringBuilder("case\tanchor\tend\tactualStart\tactualEnd\tselected\tfocus\tcalls\tmatches\n")
                fun reset() {
                    runOnIdle { state.editDraft(original); actions.clear() }
                    field.requestFocus()
                    waitForIdle()
                }
                fun checkPoint(id: String, start: Int, end: Int, copy: Boolean = false, sameAs: String? = null) {
                    waitForIdle()
                    val desired = original.copy(selection = TextRange(start, end))
                    val actual = state.draft
                    val selected = card.fetchSemanticsNode().config[SemanticsProperties.Selected]
                    val focus = field.fetchSemanticsNode().config[SemanticsProperties.Focused]
                    val expectedCard = text.indexOf(QuoteMarker) in minOf(start, end) until maxOf(start, end)
                    val frame = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                        image.encodeToData()!!.use { it.bytes }
                    }
                    frames[id] = frame
                    dir?.resolve("$id.png")?.writeBytes(frame)
                    val good = desired == actual && selected == expectedCard && focus && actions.isEmpty()
                    log.appendLine(listOf(id, start, end, actual.selection.start, actual.selection.end,
                        selected, focus, actions.size, good).joinToString("\t"))
                    if (!good) issues.add("$theme $width $id ${desired.selection} -> ${actual.selection}, selected=$selected, focus=$focus, events=$actions")
                    if (sameAs != null && !frames.getValue(sameAs).contentEquals(frame)) issues.add("$theme $width $id pixels != $sameAs")
                    if (copy) {
                        clip.plain = null
                        field.ctrl(Key.C)
                        waitForIdle()
                        val expected = text.substring(desired.selection.min, desired.selection.max)
                            .replace(QuoteMarker.toString(), "> Тесты пройдены") +
                            if (desired.selection.max == 42) "**" else ""
                        if (clip.plain != expected || actual != state.draft) issues.add("$theme $width $id clipboard ${clip.plain}")
                    }
                }
                fun move(to: Offset) {
                    field.performMouseInput { moveTo(to) }
                    waitForIdle()
                }
                fun lift() {
                    field.performMouseInput { release() }
                    waitForIdle()
                }

                reset()
                field.begin(a)
                move(l); checkPoint("P01-left", 10, 16)
                move(r); checkPoint("P01-right", 10, 17)
                move(b); checkPoint("P01-held", 10, 22)
                lift(); checkPoint("P01", 10, 22, true, "P01-held")
                reset()
                field.begin(b)
                move(r); checkPoint("P02-right", 22, 17)
                move(l); checkPoint("P02-left", 22, 16)
                move(a); checkPoint("P02-held", 22, 10, sameAs = "P01")
                lift(); checkPoint("P02", 22, 10, true, "P01")
                reset()
                field.begin(a); move(b); move(a); checkPoint("P03-back", 10, 10)
                move(first); lift(); checkPoint("P03", 10, 3, true)
                reset()
                field.begin(b); move(a); move(b); checkPoint("P04-back", 22, 22)
                move(last); lift(); checkPoint("P04", 22, 31, true)
                fun drag(id: String, x: Offset, y: Offset, start: Int, end: Int, word: Boolean = false, same: String? = null) {
                    reset()
                    field.begin(x, word)
                    move(y)
                    lift()
                    checkPoint(id, start, end, true, same)
                }
                drag("P05", l, b, 16, 22)
                drag("P06", r, a, 17, 10)
                drag("P07", l, a, 16, 10)
                drag("P08", r, b, 17, 22)
                reset()
                field.begin(a, word = true)
                checkPoint("P09-start", 9, 15)
                move(l); checkPoint("P09-left", 9, 17)
                move(r); checkPoint("P09-right", 9, 17, sameAs = "P09-left")
                move(b); lift(); checkPoint("P09", 9, 26, true)
                reset()
                field.begin(b, word = true)
                checkPoint("P10-start", 18, 26)
                move(r); checkPoint("P10-right", 26, 16)
                move(l); checkPoint("P10-left", 26, 16, sameAs = "P10-right")
                move(a); lift(); checkPoint("P10", 26, 9, true, "P09")
                reset()
                field.begin(a, word = true)
                move(last); checkPoint("P11-wide", 9, 36)
                move(b); checkPoint("P11-shrink", 9, 26, sameAs = "P09")
                move(a); checkPoint("P11-back", 9, 15, sameAs = "P09-start")
                move(first); lift(); checkPoint("P11", 15, 0, true)
                reset()
                field.begin(b, word = true)
                move(first); checkPoint("P12-wide", 26, 0)
                move(a); checkPoint("P12-shrink", 26, 9, sameAs = "P09")
                move(b); checkPoint("P12-back", 18, 26, sameAs = "P10-start")
                move(last); lift(); checkPoint("P12", 18, 36, true)
                drag("P13", a, bold, 9, 48, word = true)
                drag("P14", bold, a, 48, 9, word = true, same = "P13")
                fun shiftClick(id: String, x: Offset, y: Offset, start: Int, end: Int, same: String? = null) {
                    reset()
                    field.clickPoint(x)
                    checkPoint("$id-anchor", start, start)
                    field.shift(true)
                    field.clickPoint(y)
                    field.shift(false)
                    checkPoint(id, start, end, true, same)
                }
                shiftClick("P15", a, b, 10, 22, "P01")
                shiftClick("P16", b, a, 22, 10, "P01")
                field.shift(true)
                field.clickPoint(l); checkPoint("P17-left", 22, 16)
                field.clickPoint(r); checkPoint("P17-right", 22, 17)
                field.clickPoint(last); checkPoint("P17", 22, 31)
                field.shift(false)
                reset()
                field.clickPoint(a)
                field.shift(true)
                field.clickPoint(r); checkPoint("P18-right", 10, 17)
                field.clickPoint(l); checkPoint("P18-left", 10, 16)
                field.clickPoint(first); checkPoint("P18", 10, 3)
                field.shift(false)
                shiftClick("P19", a, trailingIcon, 10, 17)
                reset()
                field.clickPoint(a)
                field.shift(true)
                field.begin(first); move(l); move(b); lift()
                field.shift(false)
                checkPoint("P20", 10, 22, true, "P01")
                reset()
                field.clickPoint(b)
                field.shift(true)
                field.begin(last); move(r); move(a); lift()
                field.shift(false)
                checkPoint("P21", 22, 10, true, "P01")
                drag("P22", a, bold, 10, 42)
                drag("P23", bold, a, 42, 10, same = "P22")
                shiftClick("P24", a, bold, 10, 42, "P22")
                shiftClick("P25", bold, a, 42, 10, "P22")

                field.performTextInput("X")
                waitForIdle()
                if (state.draft.text != "Проверка рX**roid**.") issues.add("$width P25 replace ${state.draft.text}")
                field.ctrl(Key.Z)
                checkPoint("P25-undo", 42, 10, sameAs = "P22")

                drag("P26", a, b, 10, 22, same = "P01")
                drag("P27", b, a, 22, 10, same = "P01")
                drag("P28", a, b, 9, 26, word = true, same = "P09")
                drag("P29", b, a, 26, 9, word = true, same = "P09")
                field.shift(true)
                field.clickPoint(l)
                field.shift(false)
                checkPoint("P30", 26, 16, true, "P10-left")
                field.ctrl(Key.X)
                waitForIdle()
                if (state.draft.text != "Проверка релиза\n проверить **Android**.") issues.add("$width P30 cut ${state.draft.text}")
                field.ctrl(Key.Z)
                checkPoint("P30-undo", 26, 16, true, "P10-left")
                reset()
                field.begin(a, word = true)
                move(b)
                lift()
                field.shift(true)
                field.clickPoint(r)
                field.shift(false)
                checkPoint("P31", 9, 17, true, "P09-right")

                // A completed word drag ends its click series. A quick new
                // click at its origin must not count as a triple click.
                reset()
                field.begin(a, word = true)
                move(b)
                lift()
                field.performMouseInput {
                    advanceEventTime(40)
                    moveTo(a)
                    press()
                    release()
                }
                checkPoint("P32", 10, 10)

                fun continueWithKeyboard(
                    id: String,
                    source: Offset,
                    target: Offset,
                    key: Key,
                    opposite: Key,
                    anchor: Int,
                    changed: Int,
                    expected: Int,
                ) {
                    reset()
                    field.begin(source)
                    move(target)
                    lift()
                    field.shift(true)
                    field.performKeyInput { pressKey(key) }
                    checkPoint("$id-adjust", anchor, changed)
                    field.performKeyInput { pressKey(opposite) }
                    field.shift(false)
                    checkPoint(id, anchor, expected, true, "P01")
                }
                continueWithKeyboard("P39", a, b, Key.DirectionLeft, Key.DirectionRight, 10, 21, 22)
                continueWithKeyboard("P40", b, a, Key.DirectionRight, Key.DirectionLeft, 22, 11, 10)
                dir?.resolve("ranges.tsv")?.writeText(log.toString())
            }
        }
        assertTrue(issues.isEmpty(), issues.joinToString("\n"))
    }

    @Test fun twoReferencesAndCrLfKeepTheirOrderAndCarryOneClipboardEntry() {
        val left = "Проверка релиза"
        val right = "Осталось проверить"
        val first = MessageReference("a", "Тесты", format = OutputKind.Text)
        val second = MessageReference("b", "Сборка", format = OutputKind.Text)
        val body = "$left\r\n$QuoteMarker\r\n$QuoteMarker\r\n$right"
        val draft = ChatDraft(body, listOf(first, second), selection = TextRange(0))
        val pass = System.getenv("AURORA_MOUSE_CAPTURE")
        for (width in listOf(264, 408)) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(width + 32, 280) {
                val state = AgentChatState(ChatSnapshot("pair", draft = draft,
                    capabilities = ChatCapabilities(attachments = false)))
                val clip = LocalCopy()
                setContent {
                    CompositionLocalProvider(LocalCursorBlinkEnabled provides false, LocalClipboard provides clip) {
                        AuroraTheme(theme) {
                            Box(Modifier.fillMaxSize().padding(16.dp)) {
                                AuroraPromptComposer(state, { fail("Unexpected action $it") }, Modifier.width(width.dp))
                            }
                        }
                    }
                }
                val field = onNodeWithTag("chat-input").requestFocus()
                waitForIdle()
                val layout = field.layout()
                val lead = layout.getCursorRect(10).center
                val tail = layout.getCursorRect(layout.layoutInput.text.text.indexOf("Осталось") + 4).center
                val dir = pass?.let { File("build/visual-gate/ai-chat/mouse/$it/$theme-$width").apply { mkdirs() } }
                val log = StringBuilder("case\tanchor\tend\tactualStart\tactualEnd\tselected\tfocus\tcalls\tmatches\n")
                val shots = mutableMapOf<String, ByteArray>()
                fun pair(id: String, backwards: Boolean, byWord: Boolean = false, withShift: Boolean = false) {
                    runOnIdle { state.editDraft(draft) }
                    waitForIdle()
                    val start = if (backwards) tail else lead
                    val end = if (backwards) lead else tail
                    if (withShift) {
                        field.clickPoint(start)
                        field.shift(true)
                        field.clickPoint(end)
                        field.shift(false)
                    } else {
                        field.begin(start, word = byWord)
                        for (step in 1..8) {
                            field.performMouseInput { moveTo(start + (end - start) * (step / 8f)) }
                            waitForIdle()
                        }
                        field.performMouseInput { release() }
                    }
                    waitForIdle()
                    val lo = if (byWord) 9 else 10
                    val hi = if (byWord) 31 else 27
                    val expected = if (backwards) TextRange(hi, lo) else TextRange(lo, hi)
                    val selected = draft.copy(selection = expected)
                    assertEquals(selected, state.draft, id)
                    field.assertIsFocused()
                    val cards = onAllNodesWithTag("quote-card", useUnmergedTree = true)
                    cards.assertCountEquals(2)
                    cards[0].assertIsSelected()
                    cards[1].assertIsSelected()
                    val frame = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                        image.encodeToData()!!.use { it.bytes }
                    }
                    dir?.resolve("$id.png")?.writeBytes(frame)
                    val ref = if (byWord) "P35" else "P33"
                    assertContentEquals(shots.getOrPut(ref) { frame }, frame, id)
                    val actual = state.draft.selection
                    log.appendLine(listOf(id, expected.start, expected.end, actual.start, actual.end,
                        true, true, 0, actual == expected).joinToString("\t"))
                    clip.plain = null
                    field.ctrl(Key.C)
                    waitForIdle()
                    val renderedStart = if (byWord) "релиза" else "елиза"
                    val renderedEnd = if (byWord) "Осталось" else "Оста"
                    assertEquals("$renderedStart\r\n> Тесты\r\n> Сборка\r\n$renderedEnd", clip.plain, id)
                    assertEquals(selected, state.draft)
                }
                pair("P33", backwards = false)
                pair("P34", backwards = true)
                pair("P35", backwards = false, byWord = true)
                pair("P36", backwards = true, byWord = true)
                pair("P37", backwards = false, withShift = true)
                pair("P38", backwards = true, withShift = true)
                dir?.resolve("pair.tsv")?.writeText(log.toString())
            }
        }
    }
}
