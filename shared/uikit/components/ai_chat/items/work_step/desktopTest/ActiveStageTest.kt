@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.auroraDarkColors
import ru.aequicor.uikit.tokens.auroraLightColors

class ActiveStageTest {
    @Test fun namedStagesKeepTheirTitleAndVioletRingAtAnyPosition() {
        val call = ToolEvent("run", "Gradle", WorkStatus.Completed)
        val stage = WorkStep("build", "Check build", WorkStatus.Running, listOf(call))
        val previous = WorkStep("start", "Plan", WorkStatus.Completed, summary = "Ready")
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 630) {
            var mode by mutableStateOf(ThemeMode.AuroraLight)
            var steps by mutableStateOf(listOf(stage))
            var palette by mutableStateOf(AuroraPalette.Classic)
            setContent {
                AuroraTheme(mode, palette = palette) {
                    AuroraWorkHistory(steps, expanded = true)
                }
            }
            for (theme in ThemeMode.entries) for (colors in AuroraPalette.entries) {
                val accent = (if (theme.isDark) auroraDarkColors() else auroraLightColors()).chatQuoteReplyAccent
                for (history in listOf(listOf(stage), listOf(previous, stage),
                    listOf(previous, stage.copy(events = listOf(call, call.copy(id = "test")))))) {
                    runOnIdle { mode = theme; palette = colors; steps = history }
                    mainClock.advanceTimeBy(600)
                    onNodeWithText(stage.title, useUnmergedTree = true).assertIsDisplayed()
                    val row = onNodeWithTag("step-build").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    val pixels = captureToImage().toPixelMap()
                    val x = row.left.toInt() + 5
                    val y = row.center.y.toInt()
                    assertTrue((y - 5..y - 3).any { pixels[x, it] == accent })
                    assertNotEquals(accent, pixels[x, y])
                    onNodeWithTag("request-dots", useUnmergedTree = true).assertIsDisplayed()
                }
            }
        }
    }

    @Test fun neutralTitleSurvivesUpdatesAndYieldsToEngineTitle() {
        val pool = listOf(S.StreamingRequestTitle, S.WorkStepProcessing, S.WorkStepPreparing, S.WorkStepWorking)
        val thought = ToolEvent("think", "Размышления", WorkStatus.Completed, ToolKind.Think)
        val named = WorkEntry.Item(ToolEvent("read", "read", WorkStatus.Running), "Проверка проекта")
        val reply = workMessage("r", listOf(WorkEntry.Item(thought), named), ReplyStatus.Running)
        assertEquals(named.stageTitle, reply.steps.single().title)
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 360) {
            var language by mutableStateOf(GalleryLanguage.Russian)
            var mode by mutableStateOf(ThemeMode.AuroraLight)
            var step by mutableStateOf(WorkStep("think", "", WorkStatus.Running))
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(mode) { AuroraWorkStep(step) }
                }
            }
            val selected = pool.single {
                onAllNodesWithText(it.ru, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            for (theme in ThemeMode.entries) for (locale in GalleryLanguage.entries) {
                runOnIdle {
                    mode = theme
                    language = locale
                    step = step.copy(title = S.ChatToolReason.resolve(locale), events = listOf(thought))
                }
                mainClock.advanceTimeBy(400)
                onNodeWithText(selected.resolve(locale), useUnmergedTree = true).assertIsDisplayed()
                if (locale == GalleryLanguage.Russian) chatCapture("neutral-stage-$width-$theme")
            }
            runOnIdle { step = reply.steps.single() }
            onNodeWithText(named.stageTitle, useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText(selected.resolve(language), useUnmergedTree = true).assertDoesNotExist()
        }
    }
}
