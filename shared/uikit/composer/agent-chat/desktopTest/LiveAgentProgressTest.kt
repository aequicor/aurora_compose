@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.*
import kotlin.time.Duration.Companion.minutes
import androidx.compose.ui.geometry.Offset
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.theme.*

class LiveAgentProgressTest {
    @Test fun repeatedGrowthPreservesTheBubbleAndTheReadingPosition() = runDesktopComposeUiTest(960, 580, testTimeout = 5.minutes) {
        val entry = GalleryCatalog.requireById("agent-chat")
        val probe = MotionProbe()
        val out = File("build/visual-gate/agent-progress").apply { mkdirs() }
        setContent {
            CompositionLocalProvider(LocalMotionProbe provides probe) {
                AuroraTheme(ThemeMode.AuroraLight) { entry.content() }
            }
        }
        scenario(20)
        val next = onNodeWithTag("notes-next")
        val feed = onNodeWithTag("chat-feed")
        val tail = onNodeWithTag("chat-tail")
        val play = onNodeWithTag("notes-play")
        fun progress() = onNodeWithTag("notes-progress").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        fun capture(name: String) {
            waitForIdle()
            Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { out.resolve("$name.png").writeBytes(it.bytes) }
            }
        }
        repeat(18) { next.performClick() }
        onNodeWithTag("header-agents").performClick()
        onNodeWithTag("header-agent-agent-mobile").assertIsDisplayed()
        onNodeWithTag("header-agent-agent-tests").assertIsDisplayed()
        capture("agents")
        onNodeWithTag("header-agents-menu").performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Escape) }
        mainClock.autoAdvance = false
        play.performClick()
        next.performClick()
        feed.performMouseInput { moveTo(Offset(2f, 5f)) }
        val record = System.getenv("AURORA_PROGRESS_CAPTURE") == "1"
        if (record) repeat(18) {
            mainClock.advanceTimeBy(120)
            capture("output-$it")
        } else mainClock.advanceTimeBy(2304)
        capture("tool")
        feed.performScrollToIndex(6)
        if (record) repeat(7) {
            mainClock.advanceTimeBy(32)
            capture("appear-$it")
        }
        mainClock.advanceTimeBy(260)
        val initial = tail.assertIsDisplayed().fetchSemanticsNode()
        val phases = mutableSetOf<Float>()
        val positions = mutableSetOf<String>()
        val count = if (record) 48 else 15
        val log = out.resolve("frames.tsv").apply { writeText("time\tstep\tphase\ty\n") }
        repeat(count) { index ->
            mainClock.advanceTimeBy(if (record) 120 else 384)
            waitForIdle()
            val current = tail.assertIsDisplayed().fetchSemanticsNode()
            assertEquals(initial.id, current.id)
            assertEquals(initial.boundsInRoot, current.boundsInRoot)
            val phase = runOnIdle { probe.read("working-bubble")!!.getValue("phase") }
            phases += phase
            positions += progress()
            log.appendText("${mainClock.currentTime}\t${progress()}\t$phase\t${current.boundsInRoot.top}\n")
            if (record) capture("frame-$index")
        }
        assertTrue(positions.size >= 2, positions.toString())
        assertTrue(phases.size >= 3, phases.toString())
        play.performClick()
        mainClock.advanceTimeBy(220)
        tail.performClick()
        if (record) repeat(12) {
            mainClock.advanceTimeBy(64)
            capture("return-$it")
        }
        mainClock.advanceTimeBy(1800)
        tail.assertDoesNotExist()
        capture("returned")
    }
}
