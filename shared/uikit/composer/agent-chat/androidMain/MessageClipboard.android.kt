@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

internal actual suspend fun writeMessageClip(clipboard: Clipboard, value: MessageClip) {
    val data = when (value) {
        is MessageClip.Source -> ClipData.newPlainText("Aurora", value.text)
        is MessageClip.Formatted -> ClipData.newHtmlText("Aurora", value.plain, value.html)
    }
    clipboard.setClipEntry(ClipEntry(data))
}
