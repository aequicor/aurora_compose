package ru.aequicor.uikit.gallery.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.LocalAwtWindow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import java.awt.Cursor
import ru.aequicor.uikit.primitives.LocalFocusNavigation

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun StoryboardSurface(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val owner = LocalAwtWindow.current
    // Hot Reload skips the nested development entry point of a ComposeDialog.
    // Keep the player in the existing StoryboardHost, as in offscreen scenes.
    if (owner == null || java.lang.Boolean.getBoolean("compose.reload.isActive")) {
        content()
        return
    }

    // AWT screen bounds and Compose window geometry both use logical desktop units.
    // Applying LocalDensity here would shrink the overlay on a Retina display.
    val screen = remember(owner) { owner.graphicsConfiguration.bounds }
    val state = rememberDialogState(
        position = WindowPosition(screen.x.dp, screen.y.dp),
        size = DpSize(screen.width.dp, screen.height.dp),
    )
    DialogWindow(
        onCloseRequest = onDismiss,
        state = state,
        visible = owner.isShowing,
        title = title,
        undecorated = true,
        transparent = true,
        resizable = false,
        onPreviewKeyEvent = { event ->
            if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                onDismiss()
                true
            } else false
        },
    ) {
        if (System.getProperty("os.name").startsWith("Mac")) {
            DisposableEffect(window) {
                val listener = MacStoryboardLevel.attach(window)
                onDispose { window.removeWindowListener(listener) }
            }
        }
        // Input events in a separate dialog do not traverse the main window's theme root.
        Box(LocalFocusNavigation.current?.observer ?: Modifier, propagateMinConstraints = true) {
            content()
        }
    }
}

internal actual fun Modifier.horizontalResizeCursor(): Modifier =
    pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)))
