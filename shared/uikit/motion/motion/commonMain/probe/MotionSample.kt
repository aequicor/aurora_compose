package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/** Optional observation during a recording. No state is subscribed to in normal composition. */
class MotionProbe {
    private val readers = mutableMapOf<String, () -> Map<String, Float>>()
    fun read(name: String): Map<String, Float>? = readers[name]?.invoke()
    internal fun attach(key: String, read: () -> Map<String, Float>) { readers[key] = read }
    internal fun detach(key: String) { readers.remove(key) }
}

val LocalMotionProbe = staticCompositionLocalOf<MotionProbe?> { null }

@Composable
@AuroraInternalApi
fun observeMotion(key: String, read: () -> Map<String, Float>) {
    val probe = LocalMotionProbe.current ?: return
    val latest = rememberUpdatedState(read)
    DisposableEffect(probe, key) {
        probe.attach(key) { latest.value() }
        onDispose { probe.detach(key) }
    }
}

/** Optional, scoped to the example being inspected. No gallery dependencies in kit code. */
@AuroraInternalApi
class MotionFrame(
    val scenario: String,
    val properties: Map<String, Float>,
    val progress: Float,
    val elapsedMs: Int,
    val reversing: Boolean,
)

@AuroraInternalApi
val LocalMotionFrame = androidx.compose.runtime.compositionLocalOf<MotionFrame?> { null }
