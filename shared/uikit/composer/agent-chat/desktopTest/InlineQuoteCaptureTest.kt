@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.*
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.components.ai_chat.AuroraPromptComposer

/** The same arrow strokes are applied to the native Heartbeat editor in InlineQuoteReferenceTest. */
class InlineQuoteCaptureTest {
    @Test fun keyboard() {
        val pass = System.getenv("AURORA_QUOTE_CAPTURE") ?: return
        val dir = File("build/visual-gate/ai-chat/quote/$pass").apply { mkdirs() }
        for (width in listOf(320, 720)) runDesktopComposeUiTest(width, 224) {
            val quote = MessageReference("reply", "Релиз готов", format = OutputKind.Text)
            val state = AgentChatState(ChatSnapshot("test",
                capabilities = ChatCapabilities(attachments = false),
                draft = ChatDraft("До\n$QuoteMarker\nПосле", listOf(quote), selection = TextRange(2))))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Color.White)
                            .padding(horizontal = 3.dp).padding(top = 23.dp)) {
                            AuroraPromptComposer(state, {},
                                Modifier.fillMaxWidth().heightIn(max = 150.dp))
                        }
                    }
                }
            }
    
            val field = onNode(hasSetTextAction())
            field.requestFocus()
            waitForIdle()
            mainClock.autoAdvance = false
            val trace = StringBuilder("name\tstart\tend\tleft\ttop\twidth\theight\n")
            fun capture(label: String, arrow: Key? = null) {
                if (arrow != null) field.performKeyInput { pressKey(arrow) }
                mainClock.advanceTimeBy(48)
                waitForIdle()
                val node = field.fetchSemanticsNode()
                val range = node.config[SemanticsProperties.TextSelectionRange]
                val box = node.boundsInRoot
                trace.appendLine(listOf(label, range.start, range.end, box.left, box.top, box.width, box.height).joinToString("\t"))
                val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
                dir.resolve("$width-$label.png").writeBytes(png.bytes)
            }
            capture("initial")
            repeat(4) { capture("right-$it", Key.DirectionRight) }
            repeat(4) { capture("left-$it", Key.DirectionLeft) }
            repeat(2) { capture("down-$it", Key.DirectionDown) }
            repeat(2) { capture("up-$it", Key.DirectionUp) }
            dir.resolve("$width.tsv").writeText(trace.toString())
        }
    }
}
