package ru.aequicor.uikit.gallery

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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

internal actual fun updateGalleryDocument(language: String, background: Color): Unit = Unit
