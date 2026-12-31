package ru.aequicor.uikit.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora

/** Retarget the measured footprint, unless the host requested an immediate change. */
@Composable
internal fun Modifier.promptResize(): Modifier =
    if (Aurora.motion.normal.inWholeMilliseconds == 0L) this else smoothContentSize()

@Composable
internal fun promptTint(target: Color): Color =
    if (Aurora.motion.fast.inWholeMilliseconds == 0L) target else surfaceTint(target)

/** Only the caret is invalidated. Moving across the reference starts a visible half-cycle. */
@Composable
internal fun Modifier.quoteCaretBlink(position: Int): Modifier {
    if (!LocalWindowInfo.current.isWindowFocused) return drawWithContent {}
    if (!LocalCursorBlinkEnabled.current || Aurora.motion.normal.inWholeMilliseconds == 0L) return this
    var visible by remember(position) { mutableStateOf(true) }
    LaunchedEffect(position) {
        while (true) {
            delay(500)
            visible = !visible
        }
    }
    return drawWithContent { if (visible) drawContent() }
}
