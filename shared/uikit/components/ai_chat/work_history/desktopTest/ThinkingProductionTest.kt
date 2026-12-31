@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraWorkHistory
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** Recreate the visible portion of the production history at native scale. */
class ThinkingProductionTest {
    @Test fun history() {
        val pass = System.getenv("AURORA_THINKING_CAPTURE") ?: return
        val dir = File("build/visual-gate/thinking").apply { mkdirs() }
        val done = WorkStatus.Completed
        val excerpts = listOf(
            "The user sent a message describing a hypothesis template in Russian, with an example and generation rules, and attached a screenshot. There's a resource link to a clipboard",
            "The user's message looks like a proposal to standardize hypothesis descriptions. Looking at the screenshot: it's a hypothesis card with name \"prompt-design-code-extraction\", a",
            "Let's read testcases/skill-builder.md and relevant model files, PromptTemplates.kt, LegacyHypothesesTemplate.kt, and tests. Also inspect git status/log to see recent",
            "There are uncommitted changes from some prior work (attachments maybe). We need to be careful not to overwrite. The user's message is a new requirement about hypothesis",
            "So latest work is uncommitted attachments feature (TC 062-064 probably). The user now sends a new requirement: standardize hypothesis description around four questions with",
        )
        val names = "0 read_image grep glob 1 skill read glob grep 2 read read read pwsh 3 read read read pwsh 4 read read pwsh grep".split(' ')
        val events = List(107) { index ->
            val label = names.getOrNull(index) ?: "read"
            val excerpt = label.toIntOrNull()?.let { excerpts[it] }
            if (excerpt != null) ToolEvent("$index", S.ChatToolReason.ru, done, ToolKind.Think,
                content = listOf(ToolContent.Markdown("$excerpt additional details beyond the preview.")))
            else ToolEvent("$index", label, done, if (label == "pwsh") ToolKind.Execute else ToolKind.Other,
                content = listOf(ToolContent.Text("Result")))
        }
        runDesktopComposeUiTest(697, 1051) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Box(Modifier.fillMaxSize().background(Color(0xFF80B68D)).verticalScroll(rememberScrollState())
                            .padding(start = 40.dp, top = 27.dp)) {
                            AuroraWorkHistory(listOf(WorkStep("request", S.StreamingRequestTitle.text, done, events)),
                                Modifier.width(632.dp), expanded = true)
                        }
                    }
                }
            }
            onNodeWithTag("step-request").performSemanticsAction(SemanticsActions.OnClick)
            fun capture(name: String) {
                mainClock.advanceTimeBy(640)
                waitForIdle()
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    checkNotNull(image.encodeToData()).use { dir.resolve("pass-$pass-$name.png").writeBytes(it.bytes) }
                }
            }
            onRoot().performMouseInput { moveTo(Offset(8f, 8f)) }
            capture("open")
            onNodeWithTag("tool-0").performMouseInput { moveTo(center); click() }
            onNodeWithTag("tool-output-0").assertExists()
            capture("share")
        }
    }
}
