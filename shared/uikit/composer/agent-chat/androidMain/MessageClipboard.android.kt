@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

internal actual suspend fun writeMessageClip(clipboard: Clipboard, value: MessageClip) {
    clipboard.setClipEntry(ClipEntry(ClipData.newHtmlText("Aurora", value.plain, value.html)))
}
