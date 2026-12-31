@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration
import kotlinx.coroutines.CompletableDeferred
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ChatAttachmentTest {
    @Test fun payloadAndMimeParametersCannotBypassFileRules() {
        val caps = ChatCapabilities(maxFileBytes = 8, inlineImageBytes = 4, allowedMimeTypes = setOf("image/*"))
        val image = ChatFile("scan", "scan.png", "Image/PNG; charset=binary", size = 1)
        assertTrue(image.image)
        assertNull(image.issue(caps))
        assertEquals(FileIssue.Extension, image.copy(name = "scan.jpg").issue(caps))
        assertEquals(FileIssue.Size, image.copy(bytes = ByteArray(9)).issue(caps))
        assertEquals(FileIssue.MissingLink, image.copy(size = null, bytes = ByteArray(5)).issue(caps))
        val blank = ChatFile("empty", "scan.png", "image/png", originalUri = " ", deferred = true)
        assertEquals(FileIssue.MissingLink, blank.issue(caps.copy(allowDeferredReading = true)))
        val html = ChatFile("html", "page", "Text/HTML; charset=utf-8")
        assertTrue(html.text && html.html)
        assertEquals(FileIssue.Type, html.issue(caps))
        assertNull(html.issue(caps.copy(allowedMimeTypes = setOf("text/html"))))
    }

    @Test fun progressAndFileActionsIdentifyTheCurrentFile() = runDesktopComposeUiTest(320, 500) {
        val name = "report-".repeat(12) + "final.pdf"
        var file by mutableStateOf(ChatFile("a", name, "application/pdf", progress = 2f))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatAttachment(file, onOpen = {}, result = true, onSave = {})
            }
        }
        val open = onNodeWithTag("open-file-a")
        fun progress() = open.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(1f, progress().current)
        open.assertTextContains(name).assertTextContains("100 %")
        val menu = onNodeWithTag("file-menu-a")
        menu.assertContentDescriptionContains(name, substring = true)
        assertTrue(open.fetchSemanticsNode().boundsInRoot.right <= menu.fetchSemanticsNode().boundsInRoot.left)
        runOnIdle { file = file.copy(progress = Float.NaN) }
        assertEquals(ProgressBarRangeInfo.Indeterminate, progress())
        runOnIdle { file = file.copy(progress = null, size = Long.MAX_VALUE) }
        assertFalse(SemanticsProperties.ProgressBarRangeInfo in open.fetchSemanticsNode().config)
        open.assertTextContains("8796093022207.9 MiB")
        runOnIdle { file = file.copy(size = -1L, error = " ") }
        open.assertTextContains(S.ChatUnknownSize.ru)
        onNodeWithText(S.ChatFileError.ru).assertIsDisplayed()
    }

    @Test fun cancelledReaderCannotOverwriteASecondReadOfTheSameFile() = runDesktopComposeUiTest(700, 670) {
        val caps = ChatCapabilities(allowDeferredReading = true)
        val state = AgentChatState(ChatSnapshot("draft", capabilities = caps))
        val file = ChatFile("link", "report.txt", "text/plain", originalUri = "project:report")
        val second = CompletableDeferred<ByteArray>()
        lateinit var first: Continuation<ByteArray>
        var reads = 0
        val access = ChatFileAccess(pick = { listOf(file) }, read = {
            if (++reads == 1) suspendCoroutine { first = it } else second.await()
        })
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraPromptComposer(state, {}, services = ChatServices(files = access))
            }
        }
        onNodeWithTag("chat-attach").performClick()
        val confirm = onNodeWithTag("file-confirm")
        confirm.assertIsNotEnabled()
        val link = onNodeWithTag("file-deferred")
        link.performClick()
        confirm.assertIsEnabled()
        link.performClick()
        confirm.assertIsNotEnabled()
        runOnIdle { first.resume("stale".encodeToByteArray()) }
        confirm.assertIsNotEnabled()
        onNodeWithTag("file-name").performTextReplacement("renamed.txt")
        runOnIdle { second.complete("fresh".encodeToByteArray()) }
        confirm.assertIsEnabled().performClick()
        runOnIdle {
            assertEquals(2, reads)
            val attached = state.draft.files.single()
            assertEquals("renamed.txt", attached.name)
            assertEquals("fresh", attached.bytes?.decodeToString())
        }
    }

    @Test fun importMenuDisablesWhileBusyAndOversizedFilesSkipReading() = runDesktopComposeUiTest(700, 670) {
        val state = AgentChatState(ChatSnapshot("draft", capabilities = ChatCapabilities(maxFileBytes = 1024)))
        val pending = CompletableDeferred<List<ChatFile>>()
        var reads = 0
        val access = ChatFileAccess(pick = { pending.await() }, paste = { emptyList() },
            read = { reads++; ByteArray(0) })
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPromptComposer(state, {}, services = ChatServices(files = access))
            }
        }
        val attach = onNodeWithTag("chat-attach")
        attach.performClick()
        onNodeWithText(S.ChatPick.ru).performClick()
        attach.assertIsNotEnabled()
        runOnIdle { pending.complete(listOf(ChatFile("large", "data.pdf", "application/pdf", size = 1025))) }
        onNodeWithTag("file-confirm").assertIsNotEnabled()
        onNodeWithText(S.ChatTooLarge.ru).assertIsDisplayed()
        onNodeWithText(S.ChatCancel.ru).performClick()
        attach.assertIsEnabled()
        assertEquals(0, reads)
    }

    @Test fun draftCallbacksDoNotMutateTheFile() = runDesktopComposeUiTest(320, 300) {
        var item by mutableStateOf(ChatFile("a", "report.md", "text/markdown", size = 2048,
            error = "Offline", retryAllowed = true))
        val events = mutableListOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO),
                spacing = AuroraSpacing(extraSmall = 7.dp)) {
                AuroraChatAttachment(item, onOpen = { events += "open-${it.id}" },
                    onRemove = { events += "remove-${it.id}" },
                    onRetry = { events += "retry-${it.id}"; item = it.copy(error = null, progress = .75f) })
            }
        }
        onNodeWithText("Offline").assertIsDisplayed()
        val height = onNodeWithTag("file-a").fetchSemanticsNode().size.height
        onNodeWithTag("retry-file-a").performTouchInput { click() }
        onNodeWithText("75 %").assertIsDisplayed()
        onNodeWithTag("retry-file-a").assertDoesNotExist()
        assertTrue(onNodeWithTag("file-a").fetchSemanticsNode().size.height < height)
        runOnIdle { item = item.copy(progress = null) }
        onNodeWithText("2.0 KiB").assertIsDisplayed()
        onNodeWithTag("open-file-a").performMouseInput { moveTo(center); press(); release() }
        onNodeWithTag("remove-a").performClick()
        onNodeWithTag("file-a").assertIsDisplayed()
        assertEquals(listOf("retry-a", "open-a", "remove-a"), events)
    }

    @Test fun menuAndShortcutsFollowAvailableOperations() = runDesktopComposeUiTest(460, 360) {
        val file = ChatFile("b", "out.pdf", "application/pdf")
        var allowSave by mutableStateOf(true)
        val events = mutableListOf<ChatFile>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatAttachment(file, onOpen = { events += it }, result = true,
                    onSave = if (allowSave) ({ events += it }) else null,
                    onReveal = { fail("No original URI") })
            }
        }
        onNodeWithTag("remove-b").assertDoesNotExist()
        onNodeWithTag("preview-file-b").performClick()
        onNodeWithTag("save-file-b").performClick()
        onNodeWithTag("file-menu-b").performClick()
        onNodeWithTag("chat-action-menu").assertIsDisplayed().performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("chat-action-menu").assertDoesNotExist()
        onNodeWithTag("file-menu-b").assertIsFocused()
        assertEquals(listOf(file, file), events)
        runOnIdle { allowSave = false }
        onNodeWithTag("save-file-b").assertDoesNotExist()
        onNodeWithTag("file-menu-b").assertDoesNotExist()
    }
}
