package ru.aequicor.uikit.gallery.templates

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
fun NavigationShellTemplate(
    isDrawerOpen: Boolean,
    onDrawerOpenChange: (Boolean) -> Unit,
    sidebar: @Composable () -> Unit,
    topBar: @Composable (compact: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (compact: Boolean) -> Unit,
) {
    val colors = Aurora.colors
    val spacing = Aurora.spacing
    val motion = Aurora.motion
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompact = maxWidth < 768.dp
        if (isCompact) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    topBar(true)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        content(true)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isDrawerOpen,
                            enter = fadeIn(tween(motion.fast.toMillisInt())),
                            exit = fadeOut(tween(motion.fast.toMillisInt())),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(colors.background.copy(alpha = 0.6f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        onDrawerOpenChange(false)
                                    },
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isDrawerOpen,
                            enter = slideInHorizontally(
                                animationSpec = tween(motion.normal.toMillisInt(), easing = motion.enterEasing),
                            ) { -it } + fadeIn(tween(motion.normal.toMillisInt())),
                            exit = slideOutHorizontally(
                                animationSpec = tween(motion.normal.toMillisInt(), easing = motion.exitEasing),
                            ) { -it } + fadeOut(tween(motion.fast.toMillisInt())),
                        ) {
                            sidebar()
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                topBar(false)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Box(
                        Modifier
                            .width(spacing.sidebarWidth)
                            .fillMaxHeight(),
                    ) {
                        sidebar()
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        content(false)
                    }
                }
            }
        }
    }
}
