@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException

internal actual suspend fun writeMessageClip(clipboard: Clipboard, value: MessageClip) {
    clipboard.setClipEntry(ClipEntry(MessageTransfer(value)))
}

internal class MessageTransfer(private val content: MessageClip) : Transferable {
    private val types = arrayOf(DataFlavor.stringFlavor,
        DataFlavor("text/markdown;class=java.lang.String"), DataFlavor.selectionHtmlFlavor)
    override fun getTransferDataFlavors() = types.copyOf()
    override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.stringFlavor ||
        (flavor.representationClass == String::class.java &&
            (flavor.isMimeTypeEqual("text/markdown") || flavor.isMimeTypeEqual("text/html")))

    override fun getTransferData(flavor: DataFlavor): String {
        if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
        return when {
            flavor == DataFlavor.stringFlavor -> content.plain
            flavor.isMimeTypeEqual("text/markdown") -> content.markdown
            System.getProperty("os.name").startsWith("Windows", ignoreCase = true) -> windowsHtml(content.html)
            else -> content.html
        }
    }
}

/** HTML Format counts bytes from the first character of the ASCII header. */
internal fun windowsHtml(fragment: String): String {
    fun offset(bytes: Int) = bytes.toString().padStart(10, '0')
    fun header(start: Int, end: Int, first: Int, last: Int) = "Version:1.0\r\n" +
        "StartHTML:${offset(start)}\r\nEndHTML:${offset(end)}\r\n" +
        "StartFragment:${offset(first)}\r\nEndFragment:${offset(last)}\r\n"
    val before = "<html><body><!--StartFragment-->"
    val after = "<!--EndFragment--></body></html>"
    val start = header(0, 0, 0, 0).length
    val first = start + before.length
    val last = first + fragment.encodeToByteArray().size
    return header(start, last + after.length, first, last) + before + fragment + after
}
