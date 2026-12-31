@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class SentReplyCaptureTest {
    private val sample = "Готовы два из трёх этапов."
    private val styled = "Готовы **два из трёх** этапов. Осталось проверить переносы."

    @Test fun compareWithNativeHistory() {
        val pass = System.getenv("AURORA_SENT_CAPTURE") ?: return
        for (scale in 1..2) for (width in listOf(320, 560)) for (own in listOf(false, true)) {
            val item = MessageReference("10", if (width == 320) styled else sample, if (own) "Вы" else "Агент",
                format = if (width == 320) OutputKind.Markdown else OutputKind.Text)
            runDesktopComposeUiTest(width * scale, 104 * scale) {
                var opened = 0
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(scale.toFloat(), 1f)) {
                        AuroraTheme(ThemeMode.AuroraLight, palette = AuroraPalette.Classic) {
                            Box(Modifier.fillMaxSize().background(Aurora.colors.chatOutgoing).padding(20.dp)) {
                                AuroraMessageReply(item, Modifier.testTag("source"), fromUser = own, onFollow = { opened++ })
                            }
                        }
                    }
                }
                val dir = File("build/visual-gate/ai-chat/sent-reply/$pass/$width-$scale-$own").apply { mkdirs() }
                fun capture(name: String) {
                    Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { bitmap ->
                        bitmap.encodeToData()!!.use { dir.resolve("$name.png").writeBytes(it.bytes) }
                    }
                }
                waitForIdle()
                mainClock.advanceTimeBy(600)
                val source = onNodeWithTag("source", useUnmergedTree = true)
                val button = onNode(hasClickAction())
                val box = source.fetchSemanticsNode().boundsInRoot
                capture("open")
                dir.resolve("bounds.txt").writeText(box.toString() + "\n" + button.fetchSemanticsNode().config)
                button.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(380)
                capture("share")
                button.performMouseInput { press() }
                mainClock.advanceTimeBy(95)
                capture("press")
                button.performMouseInput { release() }
                waitForIdle()
                assertEquals(1, opened)
            }
        }
    }
}
