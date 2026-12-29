package ru.aequicor.uikit.motion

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
internal fun observeMotion(key: String, read: () -> Map<String, Float>) {
    val probe = LocalMotionProbe.current ?: return
    val latest = rememberUpdatedState(read)
    DisposableEffect(probe, key) {
        probe.attach(key) { latest.value() }
        onDispose { probe.detach(key) }
    }
}
