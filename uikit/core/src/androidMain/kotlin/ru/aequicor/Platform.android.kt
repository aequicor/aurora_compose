package ru.aequicor

import android.os.Build

class AndroidPlatform : Platform {
    override val usesTouchLayout = true
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()
