package ru.aequicor.specimens

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import ru.aequicor.uikit.components.ai_chat.AuroraWorkingBubble

@Composable
fun ReturnToLatest(history: LazyListState) {
    val scope = rememberCoroutineScope()
    if (history.canScrollBackward) {
        AuroraWorkingBubble(onClick = { scope.launch { history.animateScrollToItem(0) } })
    }
}
