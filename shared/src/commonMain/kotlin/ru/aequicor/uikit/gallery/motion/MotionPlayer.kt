package ru.aequicor.uikit.gallery.motion

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import aurora_compose.shared.generated.resources.Res
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.galleryArtworkFilter
import ru.aequicor.uikit.gallery.widestLabel
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.AnswerHandoffScenario
import ru.aequicor.uikit.motion.LongAnswerHandoffScenario
import ru.aequicor.uikit.motion.ThinkingCompletionScenario
import ru.aequicor.uikit.motion.StageHandoffScenario
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.tokens.AuroraStrings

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
    "streaming-text" -> AuroraStrings.StreamingTextMotion
    "chat-history" -> AuroraStrings.ChatMotion
    "chat-badge" -> AuroraStrings.ChatBadgeMotion
    "chat-menu" -> AuroraStrings.ChatMenuMotion
    "chat-tool" -> AuroraStrings.ChatToolMotion
    ru.aequicor.uikit.motion.ReplyJumpScenario -> AuroraStrings.ChatReplyJumpTitle
    "cascade" -> AuroraStrings.ExpandCollapse
    ThinkingCompletionScenario -> AuroraStrings.ThinkingDetailTitle
    LongAnswerHandoffScenario -> AuroraStrings.WorkLongAnswerHandoff
    AnswerHandoffScenario -> AuroraStrings.WorkAnswerHandoff
    StageHandoffScenario -> AuroraStrings.ChatDoubleThinking
    "press-expand" -> AuroraStrings.PressExpandCollapse
    "press" -> AuroraStrings.PressRelease
    "open" -> AuroraStrings.Open
    "close" -> AuroraStrings.Close
    "hover" -> AuroraStrings.Hover
    "glide" -> AuroraStrings.Highlight
    "focus" -> AuroraStrings.Focus
    "reopen" -> AuroraStrings.Reopen
    "reduced" -> AuroraStrings.ReducedMotion
    "complete" -> AuroraStrings.CompleteTask
    else -> Label { name }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun MotionPlayer(
    id: String,
    scenarios: List<String>,
    playback: PreviewPlayback? = null,
    expandedPreview: (@Composable () -> Unit)? = null,
) {
    val transport = playback ?: remember(id) { PreviewPlayback() }
    val selected = transport.scenario ?: scenarios.first()
    val theme = if (Aurora.colors.isDark) "dark" else "light"
    val hasMono = selected == "streaming-text" || selected in setOf("chat-history", "chat-badge", "chat-menu", "chat-tool")
    val variant = if (hasMono && Aurora.palette == AuroraPalette.Monochrome) "$selected-mono" else selected
    val path = "files/kit/$id/motion/$variant-$theme"
    @Composable
    fun Scenarios() {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            scenarios.forEach { name ->
                val title = scenarioTitle(name)
                Choice(title.text, selected == name, Modifier.testTag("scenario-$name").width(title.widestLabel() + 18.dp)) {
                    if (selected != name) transport.select(name)
                }
            }
        }
    }
    var failed by remember(path) { mutableStateOf(false) }
    LaunchedEffect(path) {
        if (transport.path == path) return@LaunchedEffect
        try {
            val info = Recording.parse(Res.readBytes("$path.tsv").decodeToString())
            val image = Res.readBytes("$path.png").decodeToImageBitmap()
            require(IntSize(image.width, image.height) == info.sheetSize)
            transport.index = transport.index.coerceIn(info.frames.indices)
            val recordedPreview = when (selected) {
                ThinkingCompletionScenario, StageHandoffScenario, AnswerHandoffScenario, LongAnswerHandoffScenario -> true
                else -> id == "alert"
            }
            if (transport.frame != null || (playback != null && recordedPreview)) {
                transport.frame = info.previewFrames(selected)[transport.index]
            }
            transport.path = path
            transport.clip = info to image
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            failed = true
            println("Cannot load $path: $error")
        }
    }
    val data = transport.clip?.takeIf { transport.path == path }
    val info = data?.first
    val frames = remember(info, selected) { info?.previewFrames(selected).orEmpty() }
    val thumbnails = remember(data, id) { data?.let { thumbnails(id, it.first, it.second) }.orEmpty() }
    fun seek(i: Int) {
        transport.playing = false
        transport.index = i.coerceIn(frames.indices)
        if (playback != null) playback.frame = frames[transport.index]
    }
    @Composable
    fun Controls() {
        if (expandedPreview == null || scenarios.size > 1) Scenarios()
        when {
            failed -> Text(AuroraStrings.RecordingUnavailable.text, color = Aurora.colors.danger)
            data == null -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Text(AuroraStrings.LoadingFrames.text, color = Aurora.colors.textSecondary)
            }
            else -> Playback(data.first, data.second, transport, playback == null, frames)
        }
    }
    @Composable
    fun Frames() {
        if (info != null) Keyframes(info, thumbnails, transport.index, expandedPreview != null, ::seek)
    }
    if (expandedPreview != null) {
        StoryboardWorkspace(expandedPreview, {
            Column(Modifier.fillMaxWidth().testTag("motion-player"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Controls()
            }
        }, { Frames() })
    } else {
        Column(Modifier.fillMaxWidth().testTag("motion-player"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Controls()
            Frames()
        }
    }
}

@Composable
private fun Choice(title: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = Aurora.colors
    Text(title, style = Aurora.typography.label, textAlign = TextAlign.Center, color = if (active) colors.onPrimaryContainer else colors.textSecondary,
        modifier = modifier.semantics { selected = active }
            .hoverAction(Aurora.shapes.small, if (active) colors.primaryContainer else Color.Transparent,
                hoverColor = colors.navigationSelectedHover, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp))
}

private fun thumbnails(id: String, info: Recording, image: ImageBitmap): Map<Int, BitmapPainter> {
    // Remove excess capture margins only from small-control thumbnails.
    val crop = when (id) {
        "icon-button" -> IntSize(64, 48)
        "button" -> IntSize(116, 60)
        else -> IntSize(info.width, info.height)
    }
    val size = IntSize(minOf(crop.width, info.width) * info.density, minOf(crop.height, info.height) * info.density)
    val inset = IntOffset((info.pixels.width - size.width) / 2, (info.pixels.height - size.height) / 2)
    return info.keyframes.associateWith { BitmapPainter(image, info.offset(it) + inset, size, filterQuality = FilterQuality.High) }
}

@Composable
private fun Playback(
    info: Recording,
    image: ImageBitmap,
    transport: PreviewPlayback,
    inspectPixels: Boolean,
    frames: List<ru.aequicor.uikit.motion.MotionFrame>,
) {
    val colors = Aurora.colors
    val index = transport.index
    val speed = transport.speed
    val current = info.frames[index]
    val unit = AuroraStrings.Milliseconds.text
    val painters = remember(image, info) {
        if (!inspectPixels) return@remember emptyList()
        info.frames.indices.map { frame ->
            BitmapPainter(image, info.offset(frame), info.pixels, filterQuality = FilterQuality.Medium)
        }
    }
    val nativeWidth = with(LocalDensity.current) { info.pixels.width.toDp() }
    var actualPixels by remember { mutableStateOf(false) }
    val frameRatio = info.width.toFloat() / info.height
    fun show(i: Int) {
        transport.index = i.coerceIn(info.frames.indices)
        if (!inspectPixels) transport.frame = frames[transport.index]
    }
    fun seek(i: Int) {
        transport.playing = false
        show(i)
    }
    LaunchedEffect(info, transport.playing, speed) {
        if (!transport.playing) return@LaunchedEffect
        val start = withFrameNanos { it }
        val from = info.frames[index].ms
        while (transport.playing) {
            val elapsed = from + (withFrameNanos { it } - start) / 1_000_000f * speed
            show(info.nearest(elapsed))
            if (elapsed >= info.duration) transport.playing = false
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stackControls = maxWidth < 480.dp
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (inspectPixels) Column(Modifier.fillMaxWidth().border(1.dp, colors.border, Aurora.shapes.large).smoothContentSize()) {
                Box(Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                    val frame = if (actualPixels) Modifier.horizontalScroll(rememberScrollState()).width(nativeWidth)
                        else Modifier.widthIn(max = minOf(info.width.dp, nativeWidth)).fillMaxWidth()
                    Image(painters[index], null, frame.aspectRatio(frameRatio).testTag("motion-frame"),
                        colorFilter = galleryArtworkFilter())
                }
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("${AuroraStrings.Desktop.text} · ${info.pixels.width} × ${info.pixels.height} px",
                        style = Aurora.typography.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    val nativeLabel = AuroraStrings.ActualPixels.text
                    Choice(nativeLabel, actualPixels,
                        Modifier.testTag("motion-native").semantics { contentDescription = nativeLabel }) {
                        actualPixels = !actualPixels
                    }
                }
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                maxItemsInEachRow = if (stackControls) 1 else 2,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                    val ended = index == info.frames.lastIndex
                    val action = when {
                        transport.playing -> AuroraStrings.Pause
                        ended -> AuroraStrings.Replay
                        else -> AuroraStrings.Play
                    }
                    Box(Modifier.width(108.dp)) {
                        AuroraButton(action.text, {
                            show(if (ended) 0 else index)
                            transport.playing = !transport.playing
                        }, modifier = Modifier.fillMaxWidth().testTag("motion-play"),
                            leadingIcon = if (transport.playing || ended) null else AuroraIcons.Play)
                    }
                    Spacer(Modifier.width(4.dp))
                    AuroraIconButton(AuroraIcons.ChevronLeft, AuroraStrings.PreviousFrame.text,
                        { seek(index - 1) }, Modifier.testTag("motion-previous"))
                    AuroraIconButton(AuroraIcons.ChevronRight, AuroraStrings.NextFrame.text,
                        { seek(index + 1) }, Modifier.testTag("motion-next"))
                    Text("${current.ms} / ${info.duration} $unit", style = Aurora.typography.caption,
                        color = colors.textSecondary, modifier = Modifier.testTag("motion-time").padding(horizontal = 6.dp))
                }
                Row(Modifier.align(Alignment.CenterVertically).background(colors.navigationHover, Aurora.shapes.small),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (rate in listOf(0.1f, 0.25f, 0.5f, 1f)) {
                        Choice(if (rate == 1f) "1×" else "$rate×", speed == rate) { transport.speed = rate }
                    }
                }
            }
            MotionTimeline(info, index, transport, ::seek)
        }
    }
}

@Composable
private fun Keyframes(
    info: Recording,
    thumbnails: Map<Int, BitmapPainter>,
    index: Int,
    enlarged: Boolean,
    seek: (Int) -> Unit,
) {
    val colors = Aurora.colors
    val unit = AuroraStrings.Milliseconds.text
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = if (enlarged) 14.dp else 8.dp
        val intrinsic = thumbnails.values.first().intrinsicSize
        val small = intrinsic.width <= 232f
        val tall = intrinsic.height > intrinsic.width * 2
        val columns = when {
            enlarged && tall -> (maxWidth / 184.dp).toInt().coerceIn(1, 3)
            enlarged && small -> (maxWidth / 154.dp).toInt().coerceIn(2, 3)
            enlarged -> (maxWidth / 232.dp).toInt().coerceIn(1, 3)
            else -> (maxWidth / 150.dp).toInt().coerceIn(2, 5)
        }
        val rows = (info.keyframes.size + columns - 1) / columns
        val perRow = (info.keyframes.size + rows - 1) / rows
        val tileWidth = (maxWidth - gap * (perRow - 1)) / perRow - 8.dp
        // A forced width plus aspectRatio can overflow the height cap and cover the timestamp.
        val tileSize = if (tall) {
            val height = tileWidth * (intrinsic.height / intrinsic.width)
            Modifier.height(height.coerceIn(44.dp, if (enlarged) 480.dp else 240.dp))
        } else {
            Modifier.heightIn(min = 44.dp, max = if (enlarged) 212.dp else 120.dp)
                .aspectRatio(intrinsic.width / intrinsic.height)
        }
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            info.keyframes.chunked(perRow).forEach { keys ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (i in keys) {
                        val active = i == index
                        val painter = thumbnails.getValue(i)
                        Column(Modifier.weight(1f)
                            .testTag("motion-key-$i")
                            .semantics { selected = active }
                            .hoverAction(Aurora.shapes.small, colors.surfaceInset) { seek(i) }
                            .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painter, null, Modifier.fillMaxWidth().then(tileSize)
                                .clip(Aurora.shapes.extraSmall).background(colors.background),
                                contentScale = ContentScale.Fit, colorFilter = galleryArtworkFilter())
                            Text("${info.frames[i].ms} $unit",
                                style = Aurora.typography.caption.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (active) colors.onPrimary else colors.textSecondary,
                                modifier = Modifier.fillMaxWidth().padding(top = 3.dp)
                                    .background(if (active) colors.primary else Color.Transparent, Aurora.shapes.extraSmall)
                                    .padding(vertical = 2.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    repeat(perRow - keys.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
