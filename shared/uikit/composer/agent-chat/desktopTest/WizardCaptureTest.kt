@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

/** Same data, interaction sequence and frame numbers as AuroraChatEngineParameters in AI Studio. */
class WizardCaptureTest {
    @Test fun capture() {
        val pass = System.getenv("AURORA_WIZARD_CAPTURE") ?: return
        val dir = File("build/visual-gate/ai-chat/wizard/$pass").apply { mkdirs() }
        val levels = listOf("Стандартное", "Расширенное")
        val models = listOf(ChatModel("fast", "Быстрая", levels), ChatModel("deep", "Подробная", levels))
        val engines = listOf(ChatEngine("local", "Локальный", models), ChatEngine("remote", "Удалённый", models))
        runDesktopComposeUiTest(720, 620) {
            var applied by mutableStateOf(ChatConfiguration("local", "fast", levels.first()))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Color(0xffe6f3d9)).testTag("scene").padding(24.dp)) {
                            AuroraModelPicker(ChatSettings(applied, engines), { applied = it }, {}, {})
                        }
                    }
                }
            }
            val trace = StringBuilder()
            fun frame(n: Int) {
                repeat(n) { mainClock.advanceTimeByFrame() }
                waitForIdle()
            }
            fun neutral() {
                onNodeWithTag("scene").performMouseInput { moveTo(Offset(680f, 580f), delayMillis = 0) }
            }
            fun sample(tag: String) {
                waitForIdle()
                val nodes = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                    useUnmergedTree = true).fetchSemanticsNodes()
                runOnUiThread {
                    for (node in nodes) {
                        val layouts = mutableListOf<TextLayoutResult>()
                        if (node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) != true) continue
                        val box = node.boundsInWindow
                        for (layout in layouts) {
                            val style = layout.layoutInput.style
                            trace.appendLine(listOf(tag, layout.layoutInput.text.text, box.left, box.top, box.width,
                                box.height, layout.firstBaseline, style.fontSize.value, style.fontWeight?.weight ?: 400,
                                style.lineHeight.value, style.letterSpacing.value).joinToString("\t"))
                        }
                    }
                }
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { pic ->
                    checkNotNull(pic.encodeToData()).use { data -> dir.resolve("$tag.png").writeBytes(data.bytes) }
                }
                dir.resolve("trace.tsv").writeText(trace.toString())
            }
            fun step(tag: String, action: String?) {
                if (action != null) onNodeWithTag(action).performClick()
                neutral()
                frame(1)
                sample("$tag-1")
                frame(4)
                sample("$tag-5")
                frame(25)
                sample(tag)
            }
            mainClock.advanceTimeBy(1200)
            mainClock.autoAdvance = false
            try {
                neutral()
                frame(30)
                sample("idle")
                // The original all-in-one form has neither an opener nor a back action.
                val legacy = onAllNodesWithTag("picker-engine").fetchSemanticsNodes().isEmpty()
                step("engine", if (legacy) "chat-setting-local" else "picker-engine")
                onNodeWithTag("chat-setting-remote").performMouseInput { moveTo(center) }
                frame(30)
                sample("hover")
                step("model", "chat-setting-local")
                step("reasoning", "chat-setting-fast")
                step("back", if (legacy) null else "picker-back")
                onNodeWithTag("chat-setting-fast").performClick()
                neutral()
                frame(30)
                step("select", "chat-setting-Расширенное")
            } finally {
                mainClock.autoAdvance = true
            }
        }
    }
}
