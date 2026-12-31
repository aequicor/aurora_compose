package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * The content padding is real LazyColumn padding. Use the same reverse-layout
 * scroll offset on both sides of persistence, independent of the window height.
 */
@Composable
internal fun HostedTranscript(ui: ChatUi, rows: TranscriptRows, oldestId: String) {
    val slots = ui.slots
    val list = ui.feed
    val reading = ui.reading
    val current by rememberUpdatedState(rows)
    val anchor = slots.initialAnchor
    val destination = slots.navigateTo
    val watch = slots.onReadingPosition != null
    val paginate = slots.onLoadEarlier != null
    if (watch || paginate || anchor != null) {
        LaunchedEffect(reading, watch, paginate) {
            if (!reading.restored) {
                reading.restored = true
                if (anchor != null && destination == null) {
                    val index = current.position(anchor.messageId, MessageTarget())
                    if (index != null) {
                        reading.following = false
                        list.scrollToItem(index, anchor.offsetPx.coerceAtLeast(0))
                        reading.following = !list.canScrollBackward
                    }
                }
            }
            if (watch) {
                snapshotFlow {
                    if (list.isScrollInProgress || ui.navigation.pending != null) return@snapshotFlow null
                    val index = list.firstVisibleItemIndex
                    if (index >= current.size || list.layoutInfo.visibleItemsInfo.isEmpty()) return@snapshotFlow null
                    val offset = list.firstVisibleItemScrollOffset
                    val id = if (index == 0 && offset == 0) null else current.interval(index).message.id
                    id to offset
                }.filterNotNull().collect { (id, offset) ->
                    ui.slots.onReadingPosition?.invoke(id, offset)
                }
            }
        }
        if (paginate) LaunchedEffect(reading, oldestId) {
            // One request per oldest message. Recompose and font changes must not
            // send a second request for an already loading page.
            snapshotFlow { list.layoutInfo.visibleItemsInfo.isNotEmpty() && !list.canScrollForward }
                .first { it }
            ui.slots.onLoadEarlier?.invoke()
        }
    }
    if (destination != null && rows.message(destination.sourceId) != null) {
        LaunchedEffect(ui, destination, slots.navigationSequence) {
            ui.reveal(destination)
            snapshotFlow { ui.navigation.pending == null }.first { it }
            ui.slots.onNavigated?.invoke()
        }
    }
}
