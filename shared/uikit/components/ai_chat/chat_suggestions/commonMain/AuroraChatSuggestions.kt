package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S
import ru.aequicor.uikit.motion.promptResize

/** One ordered view of results for both keyboard navigation and rendering.
 * Titles are not identifiers. Two categories may intentionally share an id. */
internal class SuggestionRows(items: List<CompletionItem>) {
    val entries = items.distinctBy { it.category to it.id }.groupBy { it.category }.values.flatten()
}

/** An inline suggestion panel. The editor owns query, popup position and key events.
 * [selectedIndex] addresses the grouped, deduplicated rows, excluding headings. */
@Composable
fun AuroraChatSuggestions(
    items: List<CompletionItem>,
    onChoose: (CompletionItem) -> Unit,
    modifier: Modifier = Modifier,
    selectedIndex: Int = 0,
    loading: Boolean = false,
    failed: Boolean = false,
    onRetry: (() -> Unit)? = null,
) {
    val rows = remember(items) { SuggestionRows(items) }
    SuggestionPanel(rows, onChoose, modifier, selectedIndex, loading, failed, onRetry)
}

@Composable
internal fun SuggestionPanel(
    rows: SuggestionRows,
    onChoose: (CompletionItem) -> Unit,
    modifier: Modifier,
    selectedIndex: Int,
    loading: Boolean,
    failed: Boolean,
    onRetry: (() -> Unit)?,
) {
    val items = rows.entries
    val colors = Aurora.colors
    val space = Aurora.spacing
    val shape = Aurora.shapes.suggestions
    val name = S.ChatSuggestions.text
    Column(
        modifier.width(334.dp).heightIn(max = 352.dp)
            .chatIsland(shape, colors.menuSurface, colors.border, raised = true)
            .promptResize().padding(space.small)
            .semantics { contentDescription = name }.testTag("chat-suggestions"),
    ) {
        val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        when {
            loading -> Text(S.ChatLoading.text, announcement, color = colors.textTertiary)
            failed -> {
                Text(S.ChatSearchFailed.text, announcement, color = colors.danger)
                if (onRetry != null) InlineAction(S.ChatRetry.text, Modifier.testTag("suggestion-retry"), onRetry)
            }
            items.isEmpty() -> Text(S.ChatNoMatches.text, announcement, color = colors.textTertiary)
            else -> {
                val list = rememberLazyListState()
                LaunchedEffect(rows, selectedIndex) {
                    if (selectedIndex !in items.indices) return@LaunchedEffect
                    val layout = list.layoutInfo
                    val row = layout.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
                    if (row == null || row.offset < layout.viewportStartOffset ||
                        row.offset + row.size > layout.viewportEndOffset
                    ) list.scrollToItem(selectedIndex)
                }
                LazyColumn(state = list) {
                    itemsIndexed(
                        items,
                        key = { _, item -> "${item.category.length}:${item.category}${item.id}" },
                        contentType = { index, item -> index == 0 || item.category != items[index - 1].category },
                    ) { index, item ->
                        if (index == 0 || item.category != items[index - 1].category) {
                            Text(item.category, Modifier.padding(space.small).semantics { heading() }, style = Aurora.typography.caption,
                                color = colors.textTertiary)
                        }
                        AuroraSuggestionItem(item, onChoose, selected = index == selectedIndex)
                    }
                }
            }
        }
    }
}
