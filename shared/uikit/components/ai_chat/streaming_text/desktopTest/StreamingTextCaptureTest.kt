@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.text.ExperimentalTextApi::class)
package ru.aequicor.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.FileFont
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.roundToInt
import kotlin.test.*
import kotlin.time.Duration.Companion.seconds
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*

/** The native widget accepts its type and color from Aurora. Supply the measured beUI theme
 * here only. A second set of tests exercises all of the unmodified Aurora palettes. */
class StreamingTextCaptureTest {
    @Test fun compareWithBrowser() {
        val pass = System.getenv("AURORA_STREAM_CAPTURE") ?: return
        val dir=File("build/visual-gate/streaming-text")
        val sample = dir.resolve("stream.txt").readText()
        val inter = FontFamily(
            FileFont(File("../shared/src/commonMain/composeResources/font/inter_regular.ttf"), FontWeight.Normal),
            FileFont(File("../shared/src/commonMain/composeResources/font/inter_medium.ttf"), FontWeight.Medium),
        )
        runDesktopComposeUiTest(width=1366,height=960) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f,1f),
                    LocalGalleryLanguage provides GalleryLanguage.English) {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        val type = Aurora.typography
                        val label = type.label.copy(fontFamily = inter, platformStyle = PlatformTextStyle(
                            spanStyle = null, paragraphStyle = PlatformParagraphStyle(FontRasterizationSettings(
                                smoothing = FontSmoothing.AntiAlias, hinting = FontHinting.None,
                                subpixelPositioning = true, autoHintingForced = false,
                            )),
                        ))
                        val palette = Aurora.colors.copy(textTertiary = Color(0xFF636363), textPrimary = Color(0xFF0B0B0B))
                        CompositionLocalProvider(LocalAuroraTypography provides type.copy(label = label),
                            LocalAuroraColors provides palette) {
                            Box(Modifier.fillMaxSize().background(Color(0xFFFCFCFC)).padding(start=419.dp, top=330.dp)) {
                                AuroraStreamingText(sample, streaming = false, modifier = Modifier.width(512.dp),
                                    duration = 9.seconds, maxHeight = 180.dp, collapseOnComplete = false)
                            }
                        }
                    }
                }
            }
            fun capture(name: String) {
                mainClock.advanceTimeBy(1000)
                waitForIdle()
                val prefix = "pass-$pass-$name"
                val tags = mapOf("root" to "streaming-text","trigger" to "stream-toggle",
                    "viewport" to "stream-viewport","list" to "stream-list")
                dir.resolve("$prefix.tsv").writeText(tags.entries.joinToString("\n") { (k,v) ->
                    val node = onNodeWithTag(v, useUnmergedTree = true).fetchSemanticsNode()
                    val xy = node.positionInRoot
                    listOf(k,xy.x.roundToInt(),xy.y.roundToInt(), node.size.width,node.size.height).joinToString("\t")
                }+"\n")
                Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                    checkNotNull(image.encodeToData()).use { dir.resolve("$prefix.png").writeBytes(it.bytes) }
                }
            }
            waitForIdle()
            val button=onNodeWithTag("stream-toggle")
            onRoot().performMouseInput {moveTo(Offset(8f,487f))}
            capture("open")
            button.performMouseInput { moveTo(center) }
            capture("share")
            onNodeWithTag("stream-viewport").performMouseInput { moveTo(center); scroll(45f) }
            capture("bottom")
        }
    }
}
