package ru.aequicor.uikit.gallery.motion

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import aurora_compose.shared.generated.resources.Res
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.theme.Aurora

internal data class Sample(val ms: Int, val properties: Map<String, Float>)
internal class Recording private constructor(
    val width: Int,
    val height: Int,
    val density: Int,
    val columns: Int,
    val frames: List<Sample>,
    markers: List<Int>,
) {
    val pixels = IntSize(width * density, height * density)
    fun offset(index: Int) = IntOffset(index % columns * pixels.width, index / columns * pixels.height)
    val duration = frames.last().ms
    init {
        require(width > 0 && height > 0 && density > 0 && columns > 0)
        require(frames.size > 1 && frames.first().ms == 0)
        require(markers.all { it in frames.indices } && markers.zipWithNext().all { (a, b) -> a < b })
        require(frames.zipWithNext().all { (a, b) -> a.ms < b.ms })
        require(frames.all { it.properties.isNotEmpty() && it.properties.values.all(Float::isFinite) })
    }
    val sheetSize = IntSize(pixels.width * columns, pixels.height * ((frames.size + columns - 1) / columns))
    val keyframes = markers.ifEmpty { (0..4).map { nearest(duration * it / 4f) }.distinct() }

    fun nearest(time: Float) = frames.indices.minBy { abs(frames[it].ms - time) }
    companion object {
        fun parse(tsv: String): Recording {
            val lines = tsv.trim().lines()
            val header = lines.first().split('\t').map(String::toInt)
            val (width, height, density, columns) = header
            val frames = lines.drop(1).map { line ->
                val values = line.split('\t')
                Sample(values.first().toInt(), values.drop(1).associate {
                    it.substringBefore('=') to it.substringAfter('=').toFloat()
                })
            }
            return Recording(width, height, density, columns, frames, header.drop(4))
        }
    }
}

private fun scenarioTitle(name: String) = when (name) {
    "cascade" -> Label("Раскрытие и сворачивание", "Expand and collapse")
    "press-expand" -> Label("Нажатие, раскрытие и сворачивание", "Press, expand and collapse")
    "press" -> Label("Нажатие и отпускание", "Press and release")
    "open" -> Label("Открытие", "Open")
    "close" -> Label("Закрытие", "Close")
    "hover" -> Label("Наведение", "Hover")
    "glide" -> Label("Подсветка", "Highlight")
    "focus" -> Label("Фокус", "Focus")
    "reopen" -> Label("Прерывание", "Reopen")
    "reduced" -> Label("Меньше движения", "Reduced motion")
    "complete" -> Label("Завершение задачи", "Complete a task")
    else -> Label(name)
}

@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun MotionPlayer(id: String, scenarios: List<String>) {
    var selected by remember(id) { mutableStateOf(scenarios.first()) }
    val theme = if (Aurora.colors.isDark) "dark" else "light"
    val path = "files/kit/$id/motion/$selected-$theme"
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        scenarios.forEach { name ->
            Choice(scenarioTitle(name).text, selected == name, Modifier.testTag("scenario-$name")) { selected = name }
        }
    }
    key(path) {
        var clip by remember { mutableStateOf<Pair<Recording, ImageBitmap>?>(null) }
        var failed by remember { mutableStateOf(false) }
        LaunchedEffect(path) {
            try {
                val info = Recording.parse(Res.readBytes("$path.tsv").decodeToString())
                val image = Res.readBytes("$path.png").decodeToImageBitmap()
                require(IntSize(image.width, image.height) == info.sheetSize)
                clip = info to image
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                failed = true
                println("Cannot load $path: $error")
            }
        }
        if (failed) Text(Label("Запись недоступна", "Recording unavailable").text, color = Aurora.colors.danger)
        clip?.let { (info, image) -> Playback(info, image) }
    }
}

@Composable
private fun Choice(title: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = Aurora.colors
    Text(title, style = Aurora.typography.label, color = if (active) colors.onPrimaryContainer else colors.textSecondary,
        modifier = modifier.semantics { selected = active }
            .hoverAction(Aurora.shapes.small, if (active) colors.primaryContainer else colors.surfaceInset, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp))
}

@Composable
private fun Playback(info: Recording, image: ImageBitmap) {
    val colors = Aurora.colors
    var index by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(0.25f) }
    val current = info.frames[index]
    val unit = Label("мс", "ms").text
    val painters = remember(image, info) {
        info.frames.indices.map { frame ->
            BitmapPainter(image, info.offset(frame), info.pixels, filterQuality = FilterQuality.Medium)
        }
    }
    val nativeWidth = with(LocalDensity.current) { info.pixels.width.toDp() }
    var actualPixels by remember { mutableStateOf(false) }
    val frameRatio = info.width.toFloat() / info.height
    fun seek(i: Int) {
        playing = false
        index = i.coerceIn(info.frames.indices)
    }
    LaunchedEffect(playing, speed) {
        if (!playing) return@LaunchedEffect
        val start = withFrameNanos { it }
        val from = info.frames[index].ms
        while (playing) {
            val elapsed = from + (withFrameNanos { it } - start) / 1_000_000f * speed
            index = info.nearest(elapsed)
            if (elapsed >= info.duration) playing = false
        }
    }
    Column(Modifier.fillMaxWidth().testTag("motion-player").clip(Aurora.shapes.large)
        .background(colors.surfaceInset).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Desktop · ${info.pixels.width} × ${info.pixels.height} px", style = Aurora.typography.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
            Text("${current.ms} / ${info.duration} $unit", style = Aurora.typography.caption, modifier = Modifier.testTag("motion-time"))
        }
        Box(Modifier.fillMaxWidth().background(colors.background, Aurora.shapes.medium).padding(10.dp),
            contentAlignment = Alignment.Center) {
            val frame = if (actualPixels) Modifier.horizontalScroll(rememberScrollState()).width(nativeWidth)
                else Modifier.widthIn(max = minOf(info.width.dp, nativeWidth)).fillMaxWidth()
            Image(painters[index], null, frame.aspectRatio(frameRatio).testTag("motion-frame"))
        }
        val seekLabel = Label("Время анимации", "Animation time").text
        Slider(value = current.ms.toFloat(), onValueChange = { seek(info.nearest(it)) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = seekLabel },
            valueRange = 0f..info.duration.toFloat(),
            colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary, inactiveTrackColor = colors.border))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val action = when {
                playing -> Label("Пауза", "Pause")
                index == info.frames.lastIndex -> Label("Повторить", "Replay")
                else -> Label("Пуск", "Play")
            }
            AuroraButton(action.text, {
                if (index == info.frames.lastIndex) index = 0
                playing = !playing
            }, modifier = Modifier.testTag("motion-play"))
            for (rate in listOf(0.1f, 0.25f, 0.5f, 1f)) {
                Choice(if (rate == 1f) "1×" else "$rate×", speed == rate) { speed = rate }
            }
            Choice(Label("Пиксель в пиксель", "Actual pixels").text, actualPixels, Modifier.testTag("motion-native")) {
                actualPixels = !actualPixels
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            current.properties.forEach { (name, value) ->
                val display = if (name == "travel" || name == "y" || name == "height" || name == "width") "${(value * 100).roundToInt() / 100f} dp"
                    else "${(value * 1000).roundToInt() / 10f}%"
                Text("$name  $display", style = Aurora.typography.code, color = colors.textSecondary)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 8.dp
            val columns = (maxWidth / 150.dp).toInt().coerceIn(2, 5)
            val rows = (info.keyframes.size + columns - 1) / columns
            val perRow = (info.keyframes.size + rows - 1) / rows
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                info.keyframes.chunked(perRow).forEach { keys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (i in keys) {
                            Column(Modifier.weight(1f)
                                .testTag("motion-key-$i")
                                .semantics { selected = i == index }
                                .hoverAction(Aurora.shapes.small, if (i == index) colors.primaryContainer else colors.background) { seek(i) }
                                .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(painters[i], null, Modifier.fillMaxWidth().heightIn(max = 120.dp).aspectRatio(frameRatio),
                                    contentScale = ContentScale.Fit)
                                Text("${info.frames[i].ms} $unit", style = Aurora.typography.caption)
                            }
                        }
                        repeat(perRow - keys.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
