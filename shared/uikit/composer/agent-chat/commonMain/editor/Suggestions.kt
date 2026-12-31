package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.popupTransition
import ru.aequicor.uikit.theme.Aurora

@Stable
internal class Suggestions(
    val query: CompletionQuery,
    val source: CompletionSource,
    val attachments: Boolean,
    val dismiss: () -> Unit,
    val choose: (CompletionItem) -> Unit,
) {
    var loading by mutableStateOf(true)
    var error by mutableStateOf(false)
    var retry by mutableIntStateOf(0)
    var rows by mutableStateOf(SuggestionRows(emptyList()))
    private val items get() = rows.entries
    var selected by mutableIntStateOf(0)

    fun handle(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown || event.isShiftPressed || event.isCtrlPressed ||
            event.isAltPressed || event.isMetaPressed) return false
        when (event.key) {
            Key.Escape -> dismiss()
            Key.DirectionUp, Key.DirectionDown -> if (items.isNotEmpty()) {
                selected = (selected + if (event.key == Key.DirectionDown) 1 else -1).mod(items.size)
            }
            Key.Enter, Key.NumPadEnter -> items.getOrNull(selected)?.let(choose)
            else -> return false
        }
        return true
    }
}

@Composable
internal fun CompletionPopup(suggestions: Suggestions?, caret: IntOffset) {
    if (suggestions == null) return
    val space = Aurora.spacing
    val motion = popupTransition(true, Aurora.motion.normal.inWholeMilliseconds == 0L, false) {}
    LaunchedEffect(suggestions, suggestions.retry) {
        suggestions.loading = true
        suggestions.error = false
        try {
            delay(95)
            val found = suggestions.source.search(suggestions.query)
            coroutineContext.ensureActive()
            suggestions.rows = SuggestionRows(
                if (suggestions.attachments) found else found.filterNot { it.action is CompletionAction.Attach }
            )
        } catch (_: Exception) {
            // Propagate cancellation of this popup. A provider's own timeout is retryable.
            coroutineContext.ensureActive()
            suggestions.error = true
        }
        suggestions.loading = false
    }
    Popup(
        popupPositionProvider = remember(caret) { ChatPopupPosition(caret) },
        onDismissRequest = suggestions.dismiss,
        properties = PopupProperties(focusable = false),
    ) {
        SuggestionPanel(
            rows = suggestions.rows,
            onChoose = suggestions.choose,
            modifier = Modifier.padding(space.extraSmall).graphicsLayer {
                alpha = motion.alpha.value
                scaleX = motion.scale.value
                scaleY = motion.scale.value
                translationY = motion.travel.value
            },
            selectedIndex = suggestions.selected,
            loading = suggestions.loading,
            failed = suggestions.error,
            onRetry = { suggestions.retry++ },
        )
    }
}
