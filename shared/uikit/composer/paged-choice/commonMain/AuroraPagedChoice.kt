package ru.aequicor.uikit.composer

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraPagination
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.components.selection.AuroraRadioGroup
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora

/** Browsing does not change the selection. Indices always refer to the complete list. */
@Composable
fun AuroraPagedChoice(
    label: String,
    options: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    page: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pageSize: Int = 4,
    enabled: Boolean = true,
) {
    require(pageSize > 0)
    val count = if (options.isEmpty()) 1 else (options.lastIndex / pageSize) + 1
    require(page in 1..count)
    val start = (page - 1) * pageSize
    val end = start + minOf(pageSize, options.size - start)
    val visible = options.subList(start, end)
    Column(
        modifier.widthIn(max = 280.dp).smoothContentSize(),
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraText(label, Modifier.weight(1f), style = Aurora.typography.label)
            AuroraText(if (visible.isEmpty()) "0" else "${start + 1}–$end / ${options.size}",
                style = Aurora.typography.caption.copy(color = Aurora.colors.textSecondary))
        }
        if (visible.isNotEmpty()) {
            AuroraRadioGroup(label, visible, selectedIndex?.takeIf { it in start until end }?.minus(start),
                { onSelect(start + it) }, enabled = enabled)
        }
        if (count > 1) {
            AuroraPagination(page, count, onPageChange, Modifier.align(Alignment.CenterHorizontally), enabled)
        }
    }
}
