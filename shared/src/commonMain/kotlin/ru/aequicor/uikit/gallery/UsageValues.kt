package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/** Per preview, not per page. The source reads the original state, including edits made while hidden. */
internal class UsageValues {
    private val bindings = mutableStateMapOf<String, State<*>>()

    fun binding(name: String): State<*>? = bindings[name]

    fun bind(name: String, state: State<*>) {
        bindings[name] = state
    }

    fun unbind(name: String, state: State<*>) {
        if (bindings[name] === state) bindings.remove(name)
    }

    // A missing binding uses the original expression. A bound null is a Kotlin literal.
    fun literal(name: String): String? {
        val state = bindings[name] ?: return null
        return when (val value = state.value) {
            null -> "null"
            is String -> value.kotlinLiteral()
            is Boolean, is Int -> value.toString()
            is List<*> -> value.map { item ->
                require(item is String) { "Expected string tags in $name" }
                item
            }.kotlinList()
            is Set<*> -> if (value.isEmpty()) "emptySet<Int>()" else value.joinToString(
                prefix = "setOf(", postfix = ")",
            ) { index ->
                require(index is Int) { "Expected section indices in $name" }
                index.toString()
            }
            else -> error("Unsupported Kotlin example value for $name")
        }
    }
}

internal val LocalUsageValues = staticCompositionLocalOf<UsageValues?> { null }

/** Gradle removes this marker from the published snippet and binds its initializer by name. */
@Composable
internal inline fun <reified T> MutableState<T>.forCode(name: String): MutableState<T> {
    val values = LocalUsageValues.current
    // Hot Reload composes the replacement before disposing the previous binding.
    // Only restore on entry. A later change to remember's keys must use the new state.
    val first = remember(values, name) { this }
    val state = remember(values, name, this) {
        if (this === first) {
            values?.binding(name)?.let { binding ->
                val previous = binding.value
                if (previous is T) value = previous
            }
        }
        this
    }
    DisposableEffect(values, name, state) {
        values?.bind(name, state)
        onDispose { values?.unbind(name, state) }
    }
    return state
}
