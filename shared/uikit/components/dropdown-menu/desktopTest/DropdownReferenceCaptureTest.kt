package ru.aequicor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DropdownReferenceCaptureTest {
    @Test
    fun captureLightGallery() = runDesktopComposeUiTest(width = 1925, height = 1245) {
        val pass = System.getenv("AURORA_VISUAL_PASS")?.toIntOrNull()
            ?: return@runDesktopComposeUiTest
        val output = File("build/visual-gate").apply { mkdirs() }
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                TestGallery()
            }
        }
        onNodeWithContentDescription("Light theme").performClick()
        onNodeWithText("Components").performClick()
        onAllNodesWithText("Dropdown Menu").onFirst().performScrollTo().performClick()
        if (System.getenv("AURORA_BORDERLESS") == "1") {
            onNodeWithTag("preview-state").performClick()
            onNodeWithText("Borderless").performClick()
        }
        val trigger = onNodeWithText("Options")
        trigger.performMouseInput {
            click(center)
            moveTo(Offset(-80f, 0f))
        }

        fun save(state: String) {
            mainClock.advanceTimeBy(1000)
            waitForIdle()
            val data = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
                .encodeToData(EncodedImageFormat.PNG) ?: error("PNG encoding failed")
            File(output, "pass-$pass-$state.png").writeBytes(data.bytes)

            val bounds = trigger.fetchSemanticsNode().boundsInRoot
            File(output, "pass-$pass-$state-bounds.tsv").writeText(
                listOf(bounds.left, bounds.top, bounds.right, bounds.bottom).joinToString("\t"),
            )
            val labels = listOf(
                "Options", "My account", "Profile", "⇧⌘P", "Billing", "⌘B",
                "Settings", "⌘,", "Share", "View", "Status bar", "Compact rows",
                "Panel", "Bottom", "Right", "Hidden", "Log out", "⇧⌘Q",
            ) + if (state == "share") listOf("Email", "Message", "Copy link") else emptyList()
            File(output, "pass-$pass-$state-baselines.tsv").printWriter(Charsets.UTF_8).use { writer ->
                for (label in labels) {
                    val node = onNodeWithText(label, useUnmergedTree = true)
                    val layouts = mutableListOf<TextLayoutResult>()
                    node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                    val baseline = node.fetchSemanticsNode().boundsInRoot.top + layouts.single().firstBaseline
                    writer.println("$label\t$baseline")
                }
            }
        }
        onNodeWithText("Log out").assertExists()
        save("open")
        val anchor = trigger.fetchSemanticsNode().boundsInRoot
        val share = onNodeWithText("Share").fetchSemanticsNode().boundsInRoot.center
        trigger.performMouseInput { moveTo(share - anchor.topLeft) }
        save("share")
        onNodeWithText("Copy link").assertExists()
    }
}
