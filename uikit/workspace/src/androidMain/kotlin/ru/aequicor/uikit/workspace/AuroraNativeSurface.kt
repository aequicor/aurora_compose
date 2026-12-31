package ru.aequicor.uikit.workspace

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Embed a host-owned native surface, such as a sandboxed WebView. The host
 * retains ownership of navigation, data and lifetime across reparenting.
 */
@Composable
fun <V : View> AuroraNativeSurface(
    view: (Context) -> V,
    modifier: Modifier = Modifier,
    update: (V) -> Unit = {},
) {
    AndroidView(
        modifier = modifier,
        factory = { FrameLayout(it) },
        update = { container ->
            val child = view(container.context)
            if (child.parent !== container) {
                (child.parent as? ViewGroup)?.removeView(child)
                container.removeAllViews()
                container.addView(child, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                ))
            }
            update(child)
        },
        onRelease = { it.removeAllViews() },
    )
}
