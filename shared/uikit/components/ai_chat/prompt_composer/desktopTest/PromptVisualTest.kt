@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import androidx.compose.ui.graphics.Brush
import ru.aequicor.uikit.theme.*

class PromptVisualTest {
    @Test fun capturePrompt() = runDesktopComposeUiTest(1160, 480) {
        val dir = File("build/visual-gate/prompt").apply { mkdirs() }
        val pass = generateSequence(0) { it + 1 }.first { !dir.resolve("pass-$it-open.png").exists() }
        val state = AgentChatState("visual")
        val file = ChatFile("note", "README.md", "text/markdown", "Aurora".encodeToByteArray())
        val services = ChatServices(files = ChatFileAccess(pick = { listOf(file) }))
        var mode by mutableStateOf(ThemeMode.AuroraLight)
        var wallpaper by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                AuroraTheme(mode) {
                    Box(Modifier.fillMaxSize().then(if (wallpaper) Modifier.background(Brush.linearGradient(
                        listOf(Color(0xff245f74), Color(0xff89af87), Color(0xff66599e))))
                        else Modifier.background(if (mode.isDark) Color(0xff233544) else Color(0xffb3d3aa)))
                        .padding(bottom = 40.dp), contentAlignment = Alignment.BottomCenter) {
                        AuroraPromptComposer(state, {}, Modifier.width(if (wallpaper) 560.dp else 1078.dp), services)
                    }
                }
            }
        }
        fun capture(label: String) {
            mainClock.advanceTimeBy(800)
            waitForIdle()
            Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { dir.resolve("pass-$pass-$label.png").writeBytes(it.bytes) }
            }
        }
        capture("open")
        onNodeWithTag("chat-input").performClick().performTextInput("Aurora")
        onNodeWithTag("chat-send").performMouseInput { moveTo(center) }
        capture("share")
        onNodeWithTag("chat-send").performMouseInput { moveTo(androidx.compose.ui.geometry.Offset(-30f, -140f)) }
        runOnIdle {
            wallpaper = true
            state.editDraft(ChatDraft("**Aurora**\nReview the `diff` and explain the changes.\n", files = listOf(file))
                .quote(MessageReference("source", "Keep the existing API.", "Alex")))
        }
        capture("rich")
        runOnIdle { mode = ThemeMode.AuroraDark }
        capture("dark")
        runOnIdle { state.editDraft(ChatDraft((1..28).joinToString("\n") { "$it. Review the **changes** in `README.md`." })) }
        capture("scroll")
        onNodeWithTag("chat-send").performClick()
        capture("stop")
    }
}
