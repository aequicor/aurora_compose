@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.*
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import ru.aequicor.uikit.theme.*

class ReplyCaptureTest {
    @Test fun headerAndActionsAreStableAtNativeResolution() {
        val pass = System.getenv("AURORA_REPLY_CAPTURE") ?: return
        for (scale in 1..2) for (palette in AuroraPalette.entries) for (mode in ThemeMode.entries) {
            runDesktopComposeUiTest(width = 663 * scale, height = 110 * scale) {
                val reference = MessageReference("source", "У меня то все замечательно", "Лягушка", format = OutputKind.Text)
                val state = AgentChatState(ChatSnapshot("demo", draft = ChatDraft(replyTo = reference),
                    capabilities = ChatCapabilities(attachments = false)))
                val actions = mutableListOf<ChatAction>()
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f),
                        LocalCursorBlinkEnabled provides false) {
                        AuroraTheme(mode, palette = palette) {
                            // Use a flat swatch sampled just outside the supplied island.
                            // The gallery and full-widget tests exercise the real wallpaper.
                            val paper = if (palette == AuroraPalette.Classic && !mode.isDark) Color(0xFF89B18F) else Aurora.colors.chatBackdrop
                            Box(Modifier.fillMaxSize().background(paper).padding(horizontal = 14.dp)
                                .padding(top = 15.dp).wrapContentHeight(Alignment.Top, unbounded = true)) {
                                AuroraPromptComposer(state, actions::add)
                            }
                        }
                    }
                }
                val dir = File("build/visual-gate/ai-chat/reply/$pass/$palette-$mode-$scale").apply { mkdirs() }
                val editor = onNodeWithTag("chat-input")
                editor.requestFocus()
                fun capture(name: String) {
                    mainClock.advanceTimeBy(680)
                    waitForIdle()
                    Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { frame ->
                        frame.encodeToData()!!.use { dir.resolve("$name.png").writeBytes(it.bytes) }
                    }
                    val ids = listOf("chat-composer", "chat-input", "chat-send", "chat-reply", "reply-author",
                        "reply-preview", "reply-follow", "reply-remove")
                    dir.resolve("$name.tsv").writeText(buildString {
                        for (id in ids) {
                            val box = onAllNodesWithTag(id, useUnmergedTree = true).fetchSemanticsNodes()
                                .singleOrNull()?.boundsInWindow ?: continue
                            appendLine(listOf(id, box.left, box.top, box.width, box.height).joinToString("\t"))
                        }
                    })
                }
                fun control(name: String) = onNodeWithTag("reply-$name", useUnmergedTree = true)
                onNodeWithTag("chat-composer").performMouseInput { moveTo(Offset(-7f, -8f)) }
                capture("open")
                control("follow").performMouseInput { moveTo(Offset(width / 3f, center.y)) }
                capture("share")
                control("remove").performMouseInput { moveTo(center) }
                capture("remove")
                onNodeWithTag("chat-composer").performMouseInput { moveTo(Offset(-7f, -8f)) }
                capture("leave")
                assertEquals(reference, state.draft.replyTo)
                assertEquals(emptyList(), actions)
            }
        }
    }
}
