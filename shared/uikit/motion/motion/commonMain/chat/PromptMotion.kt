package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora

/** Retarget the measured footprint, unless the host requested an immediate change. */
@Composable
@AuroraInternalApi
fun Modifier.promptResize(): Modifier =
    if (Aurora.motion.normal.inWholeMilliseconds == 0L) this else smoothContentSize()

/** Keep existing lines at the top. Reveal the next one only once its line box fits.
 * In a settled scroll viewport partial lines are intentional, so leave scrolling alone. */
@Composable
internal fun Modifier.promptTextResize(lines: () -> TextLayoutResult?): Modifier {
    if (Aurora.motion.normal.inWholeMilliseconds == 0L) return this
    var target by remember { mutableStateOf(0) }
    return drawWithContent {
        val layout = lines()
        if (size.height < target && layout != null && layout.lineCount > 1) {
            val last = layout.getLineForVerticalPosition(size.height)
            val edge = if (layout.getLineBottom(last) <= size.height) size.height else layout.getLineTop(last)
            clipRect(bottom = edge) { this@drawWithContent.drawContent() }
        } else drawContent()
    }.smoothContentSize().onSizeChanged { target = it.height }
}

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
