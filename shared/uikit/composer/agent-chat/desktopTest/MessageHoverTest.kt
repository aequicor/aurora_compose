@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class MessageHoverTest {
    private val task = WorkStep("run", "Проверка проекта", WorkStatus.Completed, listOf(
        ToolEvent("build", "Сборка", WorkStatus.Completed, content = listOf(ToolContent.Text("OK"))),
        ToolEvent("lint", "Проверяю интерфейс в узком окне", WorkStatus.Completed,
            content = listOf(ToolContent.Text("Готово"))),
    ))
    private val reply = AgentMessage("result", "Итог.", "14:06", steps = listOf(task))

    private fun DesktopComposeUiTest.waitFrames(frames: Int) {
        repeat(frames) { mainClock.advanceTimeByFrame() }
        waitForIdle()
    }

    @Test fun aShortBubbleDoesNotChaseThePointerAndItsTimeStaysInline() {
        for (scale in listOf(1f, 1.25f, 1.5f, 2f)) runDesktopComposeUiTest(1040, 770) {
            val state = AgentChatState(ChatSnapshot("short", listOf(reply)))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scale)) {
                    AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) }
                }
            }
            val body = onNodeWithTag("message-result")
            val button = onNodeWithTag("message-menu-result")
            val header = onNodeWithTag("toggle-work-result")
            val initial = body.fetchSemanticsNode().boundsInRoot
            val initialButton = button.fetchSemanticsNode().boundsInRoot
            val time = onNodeWithText("14:06", useUnmergedTree = true)
            val timeY = time.fetchSemanticsNode().boundsInRoot.center.y
            val line = onNodeWithTag("message-text-result", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(timeY in line.top..line.bottom, "Missing inline time at $scale")
            mainClock.autoAdvance = false
            // Floating over an invisible shortcut outside the bubble must not start a dwell.
            button.performMouseInput { moveTo(center) }
            waitFrames(52)
            header.assertDoesNotExist()
            onNodeWithTag("chat-action-menu").assertDoesNotExist()
            body.performMouseInput { moveTo(center) }
            repeat(56) { index ->
                waitFrames(1)
                assertEquals(initial, body.fetchSemanticsNode().boundsInRoot, "$scale frame $index")
                assertEquals(initialButton, button.fetchSemanticsNode().boundsInRoot)
                assertEquals(timeY, time.fetchSemanticsNode().boundsInRoot.center.y)
                if (index < 29) header.assertDoesNotExist()
            }
            assertEquals(initial.width, header.fetchSemanticsNode().boundsInRoot.width)
            header.performMouseInput { click(Offset(19f * scale, center.y)) }
            waitFrames(25)
            val expanded = body.fetchSemanticsNode().boundsInRoot
            assertTrue(expanded.width > initial.width)
            assertEquals(initial.top, expanded.top)
            header.performMouseInput { click(Offset(19f * scale, center.y)) }
            waitFrames(30)
            assertEquals(initial, body.fetchSemanticsNode().boundsInRoot)
            mainClock.autoAdvance = true
        }
    }

    @Test fun changedTextMetricsReachTheBubbleEvenWhenTheParagraphBoxKeepsItsSize() =
        runDesktopComposeUiTest(900, 560) {
            // Web font grades vary with the theme. Trigger an equivalent change to
            // glyph advances inside a fixed-size paragraph without touching the row.
            val text = "Осталось проверить интерфейс на узком экране и приложить снимки к отчёту."
            val state = AgentChatState(ChatSnapshot("metrics", listOf(AgentMessage("item", text, "14:06"))))
            var tracking by mutableStateOf(0.sp)
            var padding = 0
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    val type = Aurora.typography
                    val inset = Aurora.spacing.medium
                    padding = with(LocalDensity.current) { inset.roundToPx() * 2 }
                    val changed = type.copy(body = type.body.copy(letterSpacing = tracking))
                    CompositionLocalProvider(LocalAuroraTypography provides changed) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                    }
                }
            }
            val body = onNodeWithTag("message-item")
            val paragraph = onNodeWithText(text, useUnmergedTree = true)
            fun width() = body.fetchSemanticsNode().size.width
            fun layout(): TextLayoutResult {
                val results = mutableListOf<TextLayoutResult>()
                paragraph.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
                return results.single()
            }
            val initial = width()
            val fixed = layout().size
            var different = false
            for (spacing in listOf(.45.sp, 1.sp, 0.sp)) {
                runOnIdle { tracking = spacing }
                waitForIdle()
                val result = layout()
                assertEquals(fixed, result.size)
                val ink = (0 until result.lineCount).maxOf(result::getLineRight)
                val expected = kotlin.math.ceil(ink).toInt().coerceAtMost(fixed.width) + padding
                assertEquals(expected, width(), "The bubble must follow the new advances before the next click")
                if (spacing == 0.sp) assertEquals(initial, width()) else different = different || initial != width()
            }
            assertTrue(different)
        }

    @Test fun timeMovesOntoTheLineWithoutASuddenStepInTheBubbleHeight() {
        for (scale in listOf(1f, 1.25f, 1.5f, 2f)) runDesktopComposeUiTest(1060, 838) {
            val sample = AgentMessage("item", "Файлы проверены.", "10:25",
                steps = listOf(WorkStep("check", "Проверить файлы", WorkStatus.Completed)))
            val state = AgentChatState(ChatSnapshot("footer", listOf(sample)))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scale)) {
                    AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) }
                }
            }
            val body = onNodeWithTag("message-item")
            val time = onNodeWithText("10:25", useUnmergedTree = true)
            val text = onNodeWithText(sample.text, useUnmergedTree = true)
            val header = onNodeWithTag("toggle-work-item")
            body.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(900)
            val initial = body.fetchSemanticsNode().boundsInRoot
            val at = time.fetchSemanticsNode().boundsInRoot
            val layouts = mutableListOf<TextLayoutResult>()
            text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
            val right = layouts.single().getLineRight(0)
            assertTrue(at.top >= text.fetchSemanticsNode().boundsInRoot.bottom)
            mainClock.autoAdvance = false
            for (opening in listOf(true, false)) {
                var previous = body.fetchSemanticsNode().boundsInRoot
                var previousTime = time.fetchSemanticsNode().boundsInRoot
                header.performMouseInput { click(Offset(16f * scale, center.y)) }
                repeat(23) { i ->
                    waitFrames(1)
                    val current = body.fetchSemanticsNode().boundsInRoot
                    val line = text.fetchSemanticsNode().boundsInRoot
                    val stamp = time.fetchSemanticsNode().boundsInRoot
                    val info = "density=$scale opening=$opening frame=$i"
                    assertEquals(initial.top, current.top, info)
                    val delta = (current.height - previous.height) * if (opening) 1 else -1
                    assertTrue(delta >= -1f, "Height reversed by $delta px at $info")
                    assertTrue(kotlin.math.abs(previousTime.top - stamp.top) < 11 * scale, info)
                    if (stamp.top < line.bottom) assertTrue(stamp.left >= line.left + right, info)
                    assertTrue(current.contains(stamp.center), info)
                    previous = current
                    previousTime = stamp
                }
                if (opening) {
                    val line = text.fetchSemanticsNode().boundsInRoot
                    assertTrue(previousTime.center.y in line.top..line.bottom)
                }
            }
            assertEquals(initial, body.fetchSemanticsNode().boundsInRoot)
            assertEquals(at, time.fetchSemanticsNode().boundsInRoot)
            mainClock.autoAdvance = true
        }
    }

    @Test fun hoveringTheMenuPreservesDraftFocusAndReversesBeforeTheExitEnds() =
        runDesktopComposeUiTest(926,688) {
            val state = AgentChatState(ChatSnapshot("focus",listOf(reply)))
            setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
            val input = onNodeWithTag("chat-input")
            input.performClick().performTextInput("draft")
            val body = onNodeWithTag("message-result")
            body.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(910)
            val button = onNodeWithTag("message-menu-result")
            val badge = button.fetchSemanticsNode().boundsInWindow
            mainClock.autoAdvance = false
            button.performMouseInput { moveTo(center) }
            waitFrames(16)
            val menu = onNodeWithTag("chat-action-menu")
            val popup = menu.fetchSemanticsNode().boundsInWindow
            assertTrue(popup.contains(badge.center), "Menu must replace its badge")
            input.assertIsFocused()
            onNodeWithText(S.ChatExpandAll.ru).performMouseInput { moveTo(center) }
            waitFrames(2)
            menu.assertIsDisplayed()
            onNodeWithTag("agent-chat").performMouseInput { moveTo(Offset(15f,325f)) }
            waitFrames(4)
            menu.assertExists()
            // Keyboard activation during exit must reuse the in-flight menu without duplicates.
            button.performSemanticsAction(SemanticsActions.OnClick)
            waitFrames(19)
            onAllNodesWithTag("chat-action-menu").assertCountEquals(1)
            assertEquals(popup, menu.fetchSemanticsNode().boundsInWindow)
            menu.performKeyInput { pressKey(Key.Escape) }
            waitFrames(24)
            menu.assertDoesNotExist()
            button.assertIsFocused()
            assertEquals("draft",state.draft.text)
            mainClock.autoAdvance = true
        }

    @Test fun keyboardNavigationLightsTheChosenRowAfterARightClick() = runDesktopComposeUiTest(920, 640) {
        val state = AgentChatState(ChatSnapshot("pointer-keys", listOf(reply)))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
        onNodeWithTag("message-text-result").performMouseInput { rightClick(Offset(15f, 9f)) }
        mainClock.advanceTimeBy(500)
        val menu = onNodeWithTag("chat-action-menu")
        val bounds = menu.fetchSemanticsNode().boundsInWindow
        val first = onNodeWithText(S.ChatReply.ru)
        val last = onNodeWithText(S.ChatCopyText.ru)
        fun key(value: Key) {
            menu.performKeyInput { pressKey(value) }
            mainClock.advanceTimeBy(220)
            waitForIdle()
        }
        fun fill(): List<Color> {
            val image = captureToImage().toPixelMap()
            return listOf(first, last).map {
                image[bounds.left.toInt() + 9, it.fetchSemanticsNode().boundsInWindow.center.y.toInt()]
            }
        }
        val idle = fill()
        assertEquals(idle[0], idle[1])
        key(Key.DirectionDown)
        last.assertIsFocused()
        val second = fill()
        assertEquals(idle[0], second[0])
        assertNotEquals(idle[1], second[1])
        chatCapture("hover-keyboard-down")
        key(Key.MoveHome)
        first.assertIsFocused()
        assertEquals(second.reversed(), fill())
        key(Key.MoveEnd)
        assertEquals(second, fill())
        key(Key.DirectionUp)
        assertEquals(second.reversed(), fill())
        chatCapture("hover-keyboard-up")
        key(Key.Enter)
        menu.assertDoesNotExist()
        assertEquals(reply.id, state.draft.replyTo?.sourceId)
        onNodeWithTag("chat-input").assertIsFocused()
    }

    @Test fun linkHoverStopsAtTheLastGlyphAndDraggingNeverOpensTheLink() =
        runDesktopComposeUiTest(788,650) {
            val message = AgentMessage("link", "См. [ссылку](project:report.md)")
            val state = AgentChatState(ChatSnapshot("links",listOf(message)))
            val actions = mutableListOf<ChatAction>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, { actions += it }, Modifier.fillMaxSize())
                }
            }
            val node=onNodeWithText("См. ссылку", useUnmergedTree=true)
            val layouts=mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
            val text=layouts.single()
            val start=text.getBoundingBox(4).center
            val last=text.getBoundingBox(text.layoutInput.text.length-1)
            val end=Offset(last.right-.8f,last.center.y)
            node.performMouseInput { moveTo(start); moveTo(end) }
            mainClock.advanceTimeBy(198)
            chatCapture("hover-link")
            node.performMouseInput { click(end) }
            waitForIdle()
            assertEquals(listOf<ChatAction>(ChatAction.OpenLink("project:report.md")),actions)
            node.performMouseInput { moveTo(start); press(); moveTo(end); moveTo(start); release() }
            waitForIdle()
            assertEquals(1,actions.size)
            node.performMouseInput { rightClick(start) }
            waitForIdle()
            onNodeWithTag("chat-action-menu").assertIsDisplayed()
            assertEquals(1,actions.size)
        }

    @Test fun movingOnAndOffACompactToolPreservesTheTitleAndRevealsItsStatus() =
        runDesktopComposeUiTest(823,803) {
            val state=AgentChatState(ChatSnapshot("tools",listOf(reply)))
            var written=0
            setContent {
                val original=LocalClipboard.current
                val clipboard=remember(original) { object : Clipboard by original {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) { written++ }
                } }
                CompositionLocalProvider(LocalClipboard provides clipboard) {
                    AuroraTheme(ThemeMode.AuroraDark, palette=AuroraPalette.Monochrome) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                    }
                }
            }
            onNodeWithTag("message-result").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(900)
            onNodeWithTag("toggle-work-result").performClick()
            onNodeWithTag("step-run").performClick()
            waitForIdle()
            val item=onNodeWithTag("tool-build")
            val status=onNodeWithTag("tool-status-build", useUnmergedTree = true)
            val at=item.fetchSemanticsNode().boundsInRoot
            status.assertDoesNotExist()
            item.performMouseInput { moveTo(Offset(17f,center.y)) }
            mainClock.advanceTimeBy(360)
            status.assertExists()
            assertEquals(at,item.fetchSemanticsNode().boundsInRoot)
            chatCapture("hover-tool-mono")
            item.performMouseInput { click(Offset(14f,center.y)) }
            mainClock.advanceTimeBy(520)
            val copy=onNodeWithTag("copy-output-build")
            assertEquals(24,copy.fetchSemanticsNode().size.width)
            copy.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(735)
            chatCapture("hover-output")
            copy.performClick()
            mainClock.advanceTimeBy(64)
            assertEquals(1,written)
            copy.assert(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription,S.ChatCopied.ru))
            chatCapture("hover-copied")
            mainClock.advanceTimeBy(2050)
            copy.assert(SemanticsMatcher.keyNotDefined(androidx.compose.ui.semantics.SemanticsProperties.StateDescription))
        }

    @Test fun hoverColorsRespectTheSourceOfEachQuoteWithoutChangingItsHeight() {
        for (mode in ThemeMode.entries) for (palette in AuroraPalette.entries) {
            runDesktopComposeUiTest(870,824) {
                val draft=ChatDraft().quote(MessageReference("user","Первая цитата","Вы"))
                    .quote(MessageReference("assistant","Вторая цитата","Агент"))
                val state=AgentChatState(ChatSnapshot("quotes",listOf(UserMessage("user",ChatDraft("Сначала")),
                    AgentMessage("assistant","Затем")),draft))
                val fill = mutableListOf<Int>()
                setContent {
                    AuroraTheme(mode,palette=palette) {
                        val colors=Aurora.colors
                        SideEffect {
                            fill.clear()
                            fill += listOf(colors.chatQuoteUser,colors.chatQuoteReply,colors.chatQuoteUserHover,
                                colors.chatQuoteReplyHover).map(Color::toArgb)
                        }
                        AuroraAgentChat(state,{},Modifier.fillMaxSize())
                    }
                }
                waitForIdle()
                val cards=onAllNodesWithTag("quote-card",useUnmergedTree=true)
                cards.assertCountEquals(2)
                val bounds=cards.fetchSemanticsNodes().map { it.boundsInRoot }
                fun check(active: Int) {
                    mainClock.advanceTimeBy(290)
                    waitForIdle()
                    val image=captureToImage().toPixelMap()
                    for ((i,rect) in bounds.withIndex()) {
                        assertEquals(rect,cards[i].fetchSemanticsNode().boundsInRoot)
                        val measured=image[rect.center.x.toInt(),rect.center.y.toInt()]
                        assertEquals(fill[i + if (active==i) 2 else 0],measured.toArgb(),"$palette $mode $i")
                    }
                }
                check(-1)
                cards[0].performMouseInput { moveTo(center) }
                check(0)
                cards[1].performMouseInput { moveTo(center) }
                check(1)
                chatCapture("hover-quotes-$palette-$mode")
            }
        }
    }

    @Test fun aFileActionNeverTintsTheEntireRowOrChangesTheAttachmentName() =
        runDesktopComposeUiTest(840, 735) {
            val file = ChatFile("my-file", "Проверка.txt", "text/plain", "ok".encodeToByteArray())
            val model = AgentChatState(ChatSnapshot("file", listOf(reply.copy(files = listOf(file)))))
            val saved = mutableListOf<ChatFile>()
            val services = ChatServices(files = ChatFileAccess(save = { saved += it }))
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(model, {}, Modifier.fillMaxSize(), services = services)
                }
            }
            val title = onNodeWithText(file.name)
            val save = onNodeWithTag("save-file-my-file")
            val before = title.fetchSemanticsNode().boundsInRoot
            val at = onNodeWithTag("file-my-file").fetchSemanticsNode().boundsInRoot
            val initial = captureToImage().toPixelMap()[at.center.x.toInt(),at.center.y.toInt()]
            title.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(800)
            assertEquals(initial, captureToImage().toPixelMap()[at.center.x.toInt(),at.center.y.toInt()])
            save.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(670)
            assertEquals(before, title.fetchSemanticsNode().boundsInRoot)
            chatCapture("hover-file-action")
            save.performClick()
            waitForIdle()
            assertEquals(listOf(file),saved)
            assertTrue(model.draft.files.isEmpty())
        }

    @Test fun aDisabledMotionProfileSkipsTheMorphButRetainsTheHoverDelay() =
        runDesktopComposeUiTest(800, 675) {
            val state = AgentChatState(ChatSnapshot("none",listOf(reply)))
            val reduced = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO, slow = Duration.ZERO)
            setContent {
                AuroraTheme(ThemeMode.AuroraDark, motion = reduced) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize())
                }
            }
            mainClock.autoAdvance = false
            val body = onNodeWithTag("message-result")
            body.performMouseInput { moveTo(center) }
            waitFrames(24)
            onNodeWithTag("toggle-work-result").assertDoesNotExist()
            waitFrames(12)
            onNodeWithTag("toggle-work-result").assertIsDisplayed()
            val button = onNodeWithTag("message-menu-result")
            button.performMouseInput { moveTo(center) }
            waitFrames(3)
            val popup = onNodeWithTag("chat-action-menu")
            popup.assertIsDisplayed()
            val first = popup.fetchSemanticsNode().boundsInWindow
            assertTrue(first.contains(button.fetchSemanticsNode().boundsInWindow.center))
            val firstFrame = captureToImage().toPixelMap()
            waitFrames(17)
            val lastFrame = captureToImage().toPixelMap()
            for (x in first.left.toInt() until first.right.toInt() step 3) {
                for (y in first.top.toInt() until first.bottom.toInt() step 2) {
                    assertEquals(firstFrame[x,y],lastFrame[x,y],"Reduced motion must open directly")
                }
            }
            onNodeWithTag("agent-chat").performMouseInput { moveTo(Offset(22f,370f)) }
            waitFrames(4)
            popup.assertDoesNotExist()
            mainClock.autoAdvance = true
        }

    @Test fun theMotionInspectorUsesBothMessageRecordings() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 1040) {
            val entry = GalleryCatalog.requireById("agent-chat")
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) { WorkbenchScreen(entry, {}, compact = width == 320) }
            }
            onNodeWithTag("storyboard-expand").performScrollTo().performClick()
            waitForIdle()
            for ((scenario, key) in listOf("chat-badge" to 46, "chat-menu" to 17, "chat-tool" to 19)) {
                onNodeWithTag("scenario-$scenario").performScrollTo().performClick()
                waitForIdle()
                onNodeWithTag("motion-key-$key").performScrollTo().performClick()
                waitForIdle()
                onNodeWithTag("motion-value").assertExists()
                chatCapture("hover-motion-$width-$scenario")
            }
            onNodeWithTag("storyboard-close").performClick()
        }
    }
}
