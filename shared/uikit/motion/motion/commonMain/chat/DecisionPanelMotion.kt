package ru.aequicor.uikit.motion

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.theme.Aurora

/** Keep surrounding content in step with a changing form. Reduced motion applies its size immediately. */
@Composable
internal fun Modifier.chatDecisionPanelSize(): Modifier =
    if (Aurora.motion.normal.inWholeMilliseconds == 0L) this else smoothContentSize()
