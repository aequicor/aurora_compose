package ru.aequicor.uikit.gallery.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

// The workbench owns input even for pages without a motion player. Hot Reload can
// recreate the demo composition while its page and explicit reset revision stay the same.
internal class ExampleValues {
    private val values = mutableMapOf<String, MutableState<*>>()

    @Suppress("UNCHECKED_CAST")
    fun <T> value(key: String, initial: T): MutableState<T> =
        values.getOrPut(key) { mutableStateOf(initial) } as MutableState<T>
}

internal val LocalExampleValues = staticCompositionLocalOf<ExampleValues?> { null }

@Composable
internal fun <T> rememberExampleValue(key: String, initial: T): MutableState<T> {
    val values = LocalExampleValues.current
    return values?.value(key, initial) ?: remember(key) { mutableStateOf(initial) }
}
