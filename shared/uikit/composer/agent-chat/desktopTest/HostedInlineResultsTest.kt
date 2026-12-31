@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*

class HostedInlineResultsTest {
    private val file = ChatFile(
        "id", "result.html", "text/html", ownerMessageId = "reply", displayInline = true,
        htmlSourceUri = "/outputs/result.html",
    )

    @Test
    fun anInlinePreviewKeepsItsPlaceWhenItsContentGrows() = runDesktopComposeUiTest(410, 750) {
        var height by mutableIntStateOf(60)
        var source by mutableStateOf("До\n\n[Отчёт](result.html)\n\nПосле")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                val reply = AgentMessage("reply", source, files = listOf(file))
                val state = rememberHostedAgentChatState(ChatSnapshot("a", listOf(reply))) {}
                val services = ChatServices(htmlPreview = { result, modifier ->
                    BasicText(result.name, modifier.height(height.dp).testTag("preview"))
                })
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), services, slots = ChatSlots(readOnly = true))
            }
        }

        fun measure(showLink: Boolean) {
            waitForIdle()
            onAllNodesWithTag("preview").assertCountEquals(1)
            val preview = onNodeWithTag("preview").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            val node = onNodeWithTag("message-text-reply", useUnmergedTree = true)
            val bounds = node.fetchSemanticsNode().boundsInWindow
            val results = mutableListOf<TextLayoutResult>()
            onNode(hasText("До", substring = true) and hasText("После", substring = true), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
            val layout = results.single()
            val text = layout.layoutInput.text.text
            assertEquals(showLink, "Отчёт" in text)
            val first = layout.getBoundingBox(text.indexOf("До"))
            val last = layout.getBoundingBox(text.indexOf("После"))
            assertTrue(bounds.top + first.bottom <= preview.top, "Text above preview: $first, $bounds, $preview")
            assertTrue(bounds.top + last.top >= preview.bottom, "Text below preview: $last, $bounds, $preview")
        }
        measure(false)
        runOnIdle { height = 150 }
        measure(false)
        runOnIdle { source = "До [Отчёт](result.html).\n\nПосле" }
        measure(true)
    }

    @Test
    fun dispatchingOneFileNeverAlsoOpensTheBuiltInDialog() = runDesktopComposeUiTest(520, 670) {
        val calls = mutableListOf<Pair<String?, String>>()
        val linked = ChatFile("external", "link.txt", "text/plain", deferred = true, originalUri = "file:///work/a")
        val local = ChatFile("copy", "snapshot.txt", "text/plain", bytes = "Saved version".encodeToByteArray())
        val messages = listOf(
            AgentMessage("answer", files = listOf(linked)),
            AgentMessage("other", files = listOf(local)),
        )
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                val state = rememberHostedAgentChatState(ChatSnapshot("files", messages)) {}
                val slots = ChatSlots(readOnly = true, tryOpenFile = { owner, result ->
                    calls += owner to result.id
                    result.deferred
                })
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), slots = slots)
            }
        }
        onNodeWithTag("open-file-external").performClick()
        onNodeWithTag("chat-dialog").assertDoesNotExist()
        onNodeWithTag("open-file-copy").performClick()
        onNodeWithTag("chat-dialog").assertIsDisplayed()
        onNodeWithText("Saved version").assertIsDisplayed()
        assertEquals(listOf<Pair<String?, String>>("answer" to "external", "other" to "copy"), calls)
    }

    @Test
    fun twoOwnersWithTheSameFileIdRemainIndependentAndPlainTextFallsBackToTheEnd() =
        runDesktopComposeUiTest(470, 740) {
            val messages = listOf(
                AgentMessage("reply", "[Отчёт](result.html)", files = listOf(file)),
                AgentMessage("next", "Итог", files = listOf(file.copy(ownerMessageId = "next"))),
            )
            setContent {
                AuroraTheme(ThemeMode.AuroraDark) {
                    val state = rememberHostedAgentChatState(ChatSnapshot("a", messages)) {}
                    val services = ChatServices(htmlPreview = { result, modifier ->
                        BasicText(result.name, modifier.height(48.dp).testTag("html-${result.ownerMessageId}"))
                    })
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize(), services, slots = ChatSlots(readOnly = true))
                }
            }
            onAllNodesWithTag("html-reply").assertCountEquals(1)
            onAllNodesWithTag("html-next").assertCountEquals(1)
            val last = onNodeWithText("Итог").fetchSemanticsNode().boundsInWindow
            val preview = onNodeWithTag("html-next").fetchSemanticsNode().boundsInWindow
            assertTrue(last.bottom <= preview.top)
        }
}
