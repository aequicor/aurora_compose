@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.theme.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

// Keep logical dimensions independent of the physical capture. Render glyphs and
// paths at native HiDPI resolution rather than enlarging an existing 1x bitmap.
private const val PIXELS_PER_DP = 2
private const val COLUMNS = 5

// Capture the entire scene, including popup layers. Each sample and bitmap share the same stopped clock.
internal fun recordMotion(
    id: String, scenario: String, width: Int, height: Int, steps: Int,
    content: @Composable () -> Unit,
    probeKey: String = scenario,
    keyframes: List<Int> = emptyList(),
    measure: (DesktopComposeUiTest.() -> Map<String, Float>)? = null,
    before: DesktopComposeUiTest.() -> Unit = {},
    action: DesktopComposeUiTest.(Int) -> Unit,
) {
    if (System.getenv("AURORA_RECORD") != "1") return
    val folder = File("../shared/uikit").listFiles()!!.map { it.resolve(id) }.single { it.isDirectory }
    require(keyframes == keyframes.distinct().sorted() && keyframes.all { it in 0..steps })
    val pixelWidth = width * PIXELS_PER_DP
    val pixelHeight = height * PIXELS_PER_DP
    val sheetWidth = pixelWidth * COLUMNS
    val sheetHeight = pixelHeight * (steps / COLUMNS + 1)
    require(maxOf(sheetWidth, sheetHeight) <= 4096) { "Recording $id/$scenario exceeds the texture budget" }
    for (mode in ThemeMode.entries) runDesktopComposeUiTest(width = pixelWidth, height = pixelHeight) {
        val probe = MotionProbe()
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(PIXELS_PER_DP.toFloat(), 1f), LocalMotionProbe provides probe) {
                AuroraTheme(mode) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background), contentAlignment = Alignment.Center) { content() }
                }
            }
        }
        waitForIdle()
        before()
        waitForIdle()
        mainClock.autoAdvance = false
        val start = mainClock.currentTime
        val log = mutableListOf<String>()
        val sheet = BufferedImage(sheetWidth, sheetHeight, BufferedImage.TYPE_INT_ARGB)
        val graphics = sheet.createGraphics()
        for (frame in 0..steps) {
            if (frame > 0) {
                action(frame)
                mainClock.advanceTimeByFrame()
            }
            waitForIdle()
            val data = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
            val image = ImageIO.read(data.inputStream())
            check(image.width == pixelWidth && image.height == pixelHeight)
            graphics.drawImage(image, pixelWidth * (frame % COLUMNS), pixelHeight * (frame / COLUMNS), null)
            val measured = measure?.invoke(this).orEmpty()
            val sampled = runOnIdle { probe.read(probeKey) ?: probe.read(id) }
            val properties = sampled.orEmpty() + measured
            val values = properties.ifEmpty {
                check(id == "dropdown-menu") { "No recording probe for $id" }
                mapOf("alpha" to 0f)
            }.mapValues { (name, value) ->
                when (name) {
                    "height", "width", "travel", "y" -> value / PIXELS_PER_DP
                    else -> value
                }
            }
            log += (mainClock.currentTime - start).toString() + "\t" + values.entries.joinToString("\t") { "${it.key}=${it.value}" }
        }
        graphics.dispose()
        check(log.map { it.substringAfter('\t') }.distinct().size > 2) { "No motion: $log" }
        val prefix = if (mode.isDark) "dark" else "light"
        val target = folder.resolve("assets/motion").apply { mkdirs() }
        ImageIO.write(sheet, "png", target.resolve("$scenario-$prefix.png"))
        val header = listOf(width, height, PIXELS_PER_DP, COLUMNS).plus(keyframes).joinToString("\t")
        target.resolve("$scenario-$prefix.tsv").writeText(header + "\n" + log.joinToString("\n"))
        mainClock.autoAdvance = true
    }
}
