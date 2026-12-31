package ru.aequicor.uikit.gallery

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
internal actual fun rememberGalleryPreferences(): GalleryPreferences {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        object : GalleryPreferences {
            private val store by lazy { context.getSharedPreferences("aurora_gallery", Context.MODE_PRIVATE) }

            override fun read(key: String): String? = store.getString(key, null)

            override fun write(key: String, value: String) {
                store.edit().putString(key, value).apply()
            }
        }
    }
}

/** The gallery can use the opposite theme from the device. Keep icons readable over its canvas. */
@Composable
internal actual fun GalleryDocument(language: String, background: Color) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val bars = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(bars) {
        val status = bars.isAppearanceLightStatusBars
        val navigation = bars.isAppearanceLightNavigationBars
        onDispose {
            bars.isAppearanceLightStatusBars = status
            bars.isAppearanceLightNavigationBars = navigation
        }
    }
    SideEffect {
        val light = background.luminance() >= .5f
        bars.isAppearanceLightStatusBars = light
        bars.isAppearanceLightNavigationBars = light
    }
}
