package ru.aequicor.uikit.components.ai_chat

import android.os.Build
import android.view.View
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView

@Composable
internal actual fun WizardBackHandler(onBack: () -> Unit) = AuroraWizardBackHandler(onBack)

/**
 * Routes Android 13+ system Back to the current step of a host-owned wizard.
 * Mount inside its focusable popup with dismissOnBackPress disabled and keep
 * handling hardware Back and Escape on the popup content on older Android.
 *
 * A focusable popup owns a window separate from the Activity. Use that window's
 * dispatcher for system gestures. Hardware keys, including Escape, are handled
 * by WizardPopup so that Escape can dismiss all steps and Back moves one step.
 */
@Composable
public fun AuroraWizardBackHandler(onBack: () -> Unit) {
    if (Build.VERSION.SDK_INT < 33) return
    val view = LocalView.current
    val latest by rememberUpdatedState(onBack)
    DisposableEffect(view) {
        val callback = OnBackInvokedCallback { latest() }
        var dispatcher: OnBackInvokedDispatcher? = null
        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                dispatcher = v.findOnBackInvokedDispatcher()
                dispatcher?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
            }

            override fun onViewDetachedFromWindow(v: View) {
                dispatcher?.unregisterOnBackInvokedCallback(callback)
                dispatcher = null
            }
        }
        view.addOnAttachStateChangeListener(listener)
        if (view.isAttachedToWindow) listener.onViewAttachedToWindow(view)
        onDispose {
            view.removeOnAttachStateChangeListener(listener)
            listener.onViewDetachedFromWindow(view)
        }
    }
}
