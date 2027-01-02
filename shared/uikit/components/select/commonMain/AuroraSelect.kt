package ru.aequicor.uikit.components.dropdown

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.LocalAuroraPreferences

/**
 * A single-choice field backed by the dropdown menu. [selectedIndex] is zero-based.
 * A missing selection shows [placeholder]. The caller owns the selection.
 */
@Composable
fun AuroraSelect(
    options: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledIndices: Set<Int> = emptySet(),
) {
    val current = options.getOrNull(selectedIndex ?: -1)
    val available = enabled && options.indices.any { it !in disabledIndices }
    BoxWithConstraints(modifier) {
        val width = 240.dp.coerceIn(minWidth, maxWidth)
        // Dispose any active popup immediately if the field becomes unavailable.
        key(available) {
            AuroraDropdownMenu(reduceMotion = LocalAuroraPreferences.current.reduceMotion) {
                AuroraDropdownMenuTrigger(
                    text = current ?: placeholder,
                    modifier = Modifier.width(width).semantics {
                        contentDescription = if (current == null) placeholder else "$placeholder, $current"
                    },
                    disabled = !available,
                )
                AuroraDropdownMenuContent(Modifier.width(width)) {
                    AuroraDropdownMenuRadioGroup(
                        value = selectedIndex?.toString().orEmpty(),
                        onValueChange = { value ->
                            val index = value.toInt()
                            if (index != selectedIndex && index in options.indices && index !in disabledIndices) {
                                onSelect(index)
                            }
                        },
                    ) {
                        options.forEachIndexed { index, option ->
                            AuroraDropdownMenuRadioItem(
                                text = option,
                                value = index.toString(),
                                disabled = index in disabledIndices,
                                closeOnSelect = true,
                            )
                        }
                    }
                }
            }
        }
    }
}
