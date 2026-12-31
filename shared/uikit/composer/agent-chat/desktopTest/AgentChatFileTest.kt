@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*
import kotlinx.coroutines.CompletableDeferred
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

private fun DesktopComposeUiTest.dialogShot(name: String) {
    val dir = File("build/visual-check/agent-chat").apply { mkdirs() }
    Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
        checkNotNull(image.encodeToData()).use { File(dir, "$name.png").writeBytes(it.bytes) }
    }
}

class AgentChatFileTest {
    @Test fun editAttachmentAndSaveASeparatePng() = runDesktopComposeUiTest(940, 980) {
        val pixels = ImageBitmap(420, 240)
        Canvas(pixels).drawRect(0f, 0f, 420f, 240f, Paint().also { it.color = Color.White })
        val original = ChatFile("original", "sample.png", "image/png", preview = pixels, canLink = true)
        val state = AgentChatState(ChatSnapshot("files", draft = ChatDraft("caption"),
            capabilities = ChatCapabilities(allowDeferredReading = true)))
        val access = ChatFileAccess(pick = { listOf(original) })
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize().background(Aurora.colors.chatBackdrop),
                    ChatServices(files = access))
            }
        }
        onNodeWithTag("chat-attach").performClick()
        onNodeWithTag("file-name").assertTextContains("sample.png")
        onNodeWithTag("file-name").performTextReplacement("wrong.jpg")
        onNodeWithTag("file-confirm").assertIsNotEnabled()
        onNodeWithTag("file-name").performTextReplacement("test.png")
        onNodeWithTag("file-deferred").performClick()
        onNodeWithTag("file-deferred").assertIsSelected()
        onNodeWithTag("edit-image").performClick()
        onNodeWithTag("tool-Arrow").performClick()
        val canvas = onNodeWithTag("chat-canvas")
        canvas.assertIsDisplayed().performMouseInput {
            moveTo(center - Offset(60f, 40f))
            press()
            moveTo(center + Offset(70f, 45f))
            release()
        }
        onNodeWithTag("undo-image").assertIsEnabled().performClick()
        onNodeWithTag("redo-image").assertIsEnabled().performClick()
        onNodeWithTag("tool-rotate").performClick()
        onNodeWithTag("tool-mark").performClick()
        canvas.performMouseInput { exit() }
        canvas.performTouchInput { click(center) }
        onNodeWithTag("point-name").performTextInput("A")
        onNodeWithTag("point-apply").performClick()
        dialogShot("edited-image")
        onNodeWithTag("export-image").performClick()
        onNodeWithTag("image-long-side").performTextReplacement("210")
        onNodeWithTag("chat-setting-6").performClick()
        mainClock.advanceTimeBy(500)
        waitUntil(timeoutMillis = 8000) { onAllNodes(hasTestTag("save-image-copy") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        dialogShot("export-copy")
        onNodeWithTag("save-image-copy").performClick()
        onNodeWithTag("file-confirm").performClick()
        waitForIdle()
        val file = state.draft.files.single()
        assertNotEquals(original.id, file.id)
        assertTrue(file.deferred)
        assertEquals("caption", state.draft.text)
        assertEquals("sample.png", original.name)
        val saved = ImageIO.read(assertNotNull(file.bytes).inputStream())
        assertEquals(120, saved.width)
        assertEquals(210, saved.height)
        val mark = file.marks.single()
        assertEquals("A", mark.name)
        assertTrue(mark.x in 59..61 && mark.y in 104..106)
        // Inspect the decoded PNG. An unscaled source clipped to the new size can still contain
        // a few nonwhite pixels, but the arrow must cross the resized mark in the middle.
        val ink = (35..85).sumOf { x -> (65..145).count { y -> (saved.getRGB(x, y) ushr 8 and 255) < 230 } }
        assertTrue(ink > 85, "Only $ink arrow pixels around the resized mark")
        assertTrue((0 until saved.width).all { x -> (saved.getRGB(x, saved.height - 1) and 0xffffff) == 0xffffff })
    }

    @Test fun failedReadCanRetryWithoutDisturbingOtherFilesOrTheDraft() = runDesktopComposeUiTest(780, 690) {
        val batch = listOf(
            ChatFile("first", "first.txt", "text/plain"),
            ChatFile("second", "second.txt", "text/plain"),
        )
        val state = AgentChatState(ChatSnapshot("batch", draft = ChatDraft("keep")))
        var attempts = 0
        val access = ChatFileAccess(pick = { batch }, read = { file ->
            if (file.id == "second" && attempts++ == 0) error("Lost access")
            file.name.encodeToByteArray()
        })
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), ChatServices(files = access))
            }
        }
        onNodeWithTag("chat-attach").performClick()
        onNodeWithTag("file-confirm").assertIsEnabled().performClick()
        onNodeWithText(S.ChatFileError.ru).assertIsDisplayed()
        onNodeWithTag("file-confirm").assertIsNotEnabled()
        assertEquals("first", state.draft.files.single().id)
        onNodeWithText(S.ChatRetry.ru).performClick()
        onNodeWithTag("file-name").assertTextContains("second.txt")
        onNodeWithTag("file-confirm").assertIsEnabled().performClick()
        assertEquals(listOf("first.txt", "second.txt"), state.draft.files.map { it.bytes?.decodeToString() })
        onNodeWithTag("draft-file-second").performClick()
        onNodeWithTag("remove-second").performClick()
        assertEquals("keep", state.draft.text)
        assertEquals("first", state.draft.files.single().id)
    }

    @Test fun cancellingOneReadCannotReplaceTheNextPreview() = runDesktopComposeUiTest(780, 690) {
        val pending = CompletableDeferred<ByteArray>()
        val batch = listOf(
            ChatFile("first", "slow.txt", "text/plain"),
            ChatFile("second", "linked.txt", "text/plain", originalUri = "project:linked", deferred = true),
        )
        val state = AgentChatState(ChatSnapshot("batch", draft = ChatDraft("keep"),
            capabilities = ChatCapabilities(allowDeferredReading = true)))
        val reads = mutableListOf<String>()
        val access = ChatFileAccess(pick = { batch }, read = { file ->
            reads += file.id
            pending.await()
        })
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), ChatServices(files = access))
            }
        }
        onNodeWithTag("chat-attach").performClick()
        onNodeWithTag("file-confirm").assertIsNotEnabled()
        onNodeWithText(S.ChatCancel.ru).performClick()
        onNodeWithTag("file-name").assertTextContains("linked.txt")
        runOnIdle { pending.complete("stale".encodeToByteArray()) }
        onNodeWithTag("file-deferred").assertIsSelected()
        onNodeWithTag("file-confirm").assertIsEnabled().performClick()
        onNodeWithTag("chat-input").assertIsFocused()
        assertEquals(listOf("first"), reads)
        val command = assertNotNull(state.send())
        assertEquals("project:linked", command.content.files.single().originalUri)
        assertNull(command.content.files.single().bytes)
        assertEquals("keep", command.content.text)
    }

    @Test fun narrowDialogSupportsSettingsAndEscape() = runDesktopComposeUiTest(320, 740) {
        showChat()
        scenario(4)
        onAllNodesWithText("Results.png").onLast().performClick()
        onNodeWithTag("edit-image").performScrollTo().performClick()
        onNodeWithTag("tool-crop").performClick()
        onNodeWithTag("chat-setting-Square").performScrollTo().performClick()
        dialogShot("narrow-crop")
        onNodeWithTag("crop-apply").performScrollTo().performClick()
        onNodeWithText(S.ChatCancel.ru).performClick()
        onNodeWithTag("file-name").performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("chat-dialog").assertDoesNotExist()
        onNodeWithTag("picker-model").performClick()
        onNodeWithTag("chat-setting-lite").performClick()
        onNodeWithTag("apply-settings").performClick()
        mainClock.advanceTimeBy(520)
        onNodeWithTag("chat-dialog").assertDoesNotExist()
        onNodeWithTag("model-picker").assertDoesNotExist()
        onNodeWithText("Aurora Mini", substring = true).assertExists()
    }
}
