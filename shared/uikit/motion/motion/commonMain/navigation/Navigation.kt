package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
@AuroraInternalApi
fun <T> PageTransition(route: T, content: @Composable (T) -> Unit) {
    val motion = Aurora.motion
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            (fadeIn(tween(motion.normal.toMillisInt())) +
                slideInVertically(
                    animationSpec = tween(motion.normal.toMillisInt(), easing = motion.enterEasing),
                ) { fullHeight -> fullHeight / 24 }) togetherWith
                fadeOut(tween(motion.fast.toMillisInt()))
        },
        label = "galleryRoute",
    ) { currentRoute ->
        content(currentRoute)
    }
}

@Composable
@AuroraInternalApi
fun ScrimTransition(isDrawerOpen: Boolean, content: @Composable () -> Unit) {
    val motion = Aurora.motion
    AnimatedVisibility(
        visible = isDrawerOpen,
        enter = fadeIn(tween(motion.fast.toMillisInt())),
        exit = fadeOut(tween(motion.fast.toMillisInt())),
    ) {
        content()
    }
}

@Composable
@AuroraInternalApi
fun DrawerTransition(isDrawerOpen: Boolean, content: @Composable () -> Unit) {
    val motion = Aurora.motion
    AnimatedVisibility(
        visible = isDrawerOpen,
        enter = slideInHorizontally(
            animationSpec = tween(motion.normal.toMillisInt(), easing = motion.enterEasing),
        ) { -it } + fadeIn(tween(motion.normal.toMillisInt())),
        exit = slideOutHorizontally(
            animationSpec = tween(motion.normal.toMillisInt(), easing = motion.exitEasing),
        ) { -it } + fadeOut(tween(motion.fast.toMillisInt())),
    ) {
        content()
    }
}
