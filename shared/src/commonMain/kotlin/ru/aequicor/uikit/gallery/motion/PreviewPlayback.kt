package ru.aequicor.uikit.gallery.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.motion.MotionFrame
import ru.aequicor.uikit.motion.ThinkingCompletionScenario
import ru.aequicor.uikit.motion.StageHandoffScenario

/** The player owns time. Direct interaction hands control back to the demo. */
@Stable
internal class PreviewPlayback {
    val opener = FocusRequester()
    var open: () -> Unit = {}
    var frame by mutableStateOf<MotionFrame?>(null)
    var playing by mutableStateOf(false)
    var index by mutableIntStateOf(0)
    var speed by mutableFloatStateOf(.25f)
    var scenario by mutableStateOf<String?>(null)
    var property by mutableStateOf<String?>(null)
    var clip by mutableStateOf<Pair<Recording, ImageBitmap>?>(null)
    var path: String? = null
    private val values = mutableMapOf<String, MutableState<*>>()

    // Each page owns its keys. Keep demo input in memory across the overlay boundary.
    @Suppress("UNCHECKED_CAST")
    fun <T> value(key: String, initial: T): MutableState<T> =
        values.getOrPut(key) { mutableStateOf(initial) } as MutableState<T>

    fun reset() {
        release()
        values.clear()
    }

    fun select(name: String) {
        if (scenario != name) {
            release()
            index = 0
            scenario = name
            property = null
        }
    }

    fun release() {
        playing = false
        frame = null
    }
}

internal val LocalPlayback = staticCompositionLocalOf<PreviewPlayback?> { null }

// Reset demo data without disposing the controls and losing their in-flight layout transitions.
internal val LocalExampleRevision = compositionLocalOf { 0 }

@Composable
internal fun <T> rememberExampleValue(key: String, initial: T): MutableState<T> {
    val playback = LocalPlayback.current
    return remember(playback, key, LocalExampleRevision.current) { playback?.value(key, initial) ?: mutableStateOf(initial) }
}

/** Map recorded distances to the current example's layout, including translated content. */
internal fun Recording.previewFrames(scenario: String): List<MotionFrame> {
    val channel = when (scenario) {
        ThinkingCompletionScenario -> "headReveal"
        StageHandoffScenario -> "handoff"
        "press-expand" -> "height"
        "hover" -> "luminance"
        "focus", "glide" -> "y"
        "cascade" -> "reveal"
        "complete" -> "strike"
        else -> "alpha"
    }
    val start = frames.first().properties[channel] ?: 0f
    val change = frames.map { (it.properties[channel] ?: start) - start }
    val peak = change.maxBy { abs(it) }
    val outward = change.map { if (peak == 0f) 0f else (it / peak).coerceIn(0f, 1f) }
    val begin = (outward.indexOfFirst { it > 0f } - 1).coerceAtLeast(0)
    val turn = outward.indexOfLast { it == 1f }
    return frames.mapIndexed { index, sample ->
        val reversing = turn >= 0 && index > turn
        val origin = if (reversing) turn else begin
        MotionFrame(scenario, sample.properties, outward[index],
            (sample.ms - frames[origin].ms).coerceAtLeast(0), reversing)
    }
}

@Composable
internal fun LiveMotion(content: @Composable () -> Unit) {
    val playback = LocalPlayback.current
    if (playback == null) {
        content()
        return
    }
    Box(Modifier.pointerInput(playback) {
        awaitPointerEventScope {
            while (true) {
                if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) playback.release()
            }
        }
    }.onPreviewKeyEvent {
        if (it.type == KeyEventType.KeyDown && it.key != Key.Tab) playback.release()
        false
    }) {
        CompositionLocalProvider(LocalMotionFrame provides playback.frame) { content() }
    }
}
