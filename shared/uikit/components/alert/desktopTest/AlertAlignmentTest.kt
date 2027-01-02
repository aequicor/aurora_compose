@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.AuroraAlert
import ru.aequicor.uikit.components.AuroraStatusTone
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class AlertAlignmentTest {
    @Test
    fun iconsStayCenteredWithAndWithoutWrappedText() {
        val folder = File("build/visual-check/alert-alignment").apply { mkdirs() }
        val report = folder.resolve("centers.csv").apply { writeText("case,element,expectedY,actualY,deltaPx\n") }
        val failures = mutableListOf<String>()
        for (width in listOf(256, 504)) for (theme in ThemeMode.entries) {
            runDesktopComposeUiTest(width * 2, 600) {
                var detail by mutableStateOf(S.NoticeDetail.ru)
                var touch by mutableStateOf(false)
                setContent {
                    CompositionLocalProvider(
                        LocalDensity provides Density(2f),
                        LocalAuroraPreferences provides AuroraPreferences(touchLayout = touch),
                    ) {
                        AuroraTheme(theme) {
                            AuroraAlert(S.NoticeSample.ru, detail, Modifier.width(width.dp).testTag("alert"),
                                tone = AuroraStatusTone.Success, onDismiss = {})
                        }
                    }
                }
                val alert = onNodeWithTag("alert")
                for (isTouch in listOf(false, true)) {
                    for (lines in listOf(1, 0, 3)) {
                        runOnIdle {
                            touch = isTouch
                            detail = List(lines) { S.NoticeDetail.ru }.joinToString("\n")
                        }
                        waitForIdle()
                        val name = "$theme-$width-$isTouch-$lines"
                        val frame = alert.captureToImage()
                        val pixels = frame.toPixelMap()
                        val mid = frame.height / 2f
                        val background = pixels[20, frame.height / 2].toArgb()
                        // Inspect ink, not just layout bounds. Stay inside the flat part of the surface.
                        fun inkCenter(xs: IntRange): Float {
                            val rows = (0 until frame.height).filter { y ->
                                xs.any { x -> pixels[x, y].toArgb() != background }
                            }
                            return (rows.first() + rows.last() + 1) / 2f
                        }
                        fun checkCenter(part: String, y: Float) {
                            val delta = y - mid
                            report.appendText("$name,$part,$mid,$y,$delta\n")
                            if (abs(delta) > 1f) failures += "$name $part $delta px"
                        }
                        val close = onNodeWithContentDescription(S.FeedbackDismiss.ru).fetchSemanticsNode().boundsInRoot
                        val x = (close.center.x - alert.fetchSemanticsNode().boundsInRoot.left).toInt()
                        checkCenter("status", inkCenter(24 until 60))
                        checkCenter("close", inkCenter(x - 16 until x + 16))
                        val title = onNodeWithText(S.NoticeSample.ru, true).fetchSemanticsNode().boundsInRoot
                        val bottom = if (detail.isEmpty()) title.bottom else
                            onNodeWithText(detail, true).fetchSemanticsNode().boundsInRoot.bottom
                        checkCenter("text", (title.top + bottom) / 2f - alert.fetchSemanticsNode().boundsInRoot.top)
                        Image.makeFromBitmap(frame.asSkiaBitmap()).use { image ->
                            checkNotNull(image.encodeToData()).use { folder.resolve("$name.png").writeBytes(it.bytes) }
                        }
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }
}
