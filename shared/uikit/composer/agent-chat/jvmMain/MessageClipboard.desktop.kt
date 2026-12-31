@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException

internal actual suspend fun writeMessageClip(clipboard: Clipboard, value: MessageClip) {
    val transfer = when (value) {
        is MessageClip.Source -> StringSelection(value.text)
        is MessageClip.Formatted -> MessageTransfer(value)
    }
    clipboard.setClipEntry(ClipEntry(transfer))
}

/** Offer a fragment. AWT handles the native CF_HTML envelope on Windows, including UTF-8 byte offsets. */
internal class MessageTransfer(private val content: MessageClip.Formatted) : Transferable {
    private val markdown = DataFlavor("text/markdown;class=java.lang.String")
    private val types = arrayOf(DataFlavor.stringFlavor, markdown, DataFlavor.fragmentHtmlFlavor)
    override fun getTransferDataFlavors() = types.copyOf()
    override fun isDataFlavorSupported(flavor: DataFlavor) = flavor in types
    override fun getTransferData(flavor: DataFlavor): String = when (flavor) {
        DataFlavor.stringFlavor -> content.plain
        markdown -> content.markdown
        DataFlavor.fragmentHtmlFlavor -> content.html
        else -> throw UnsupportedFlavorException(flavor)
    }
}
