package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.UUID
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat

@AuroraInternalApi
actual fun ImageBitmap.encodeChatPng(): ByteArray =
    org.jetbrains.skia.Image.makeFromBitmap(asSkiaBitmap()).use {
        checkNotNull(it.encodeToData(EncodedImageFormat.PNG)).use { encoded -> encoded.bytes }
    }

private fun File.chatFile() = ChatFile(
    id = UUID.randomUUID().toString(), name = name,
    mime = Files.probeContentType(toPath()) ?: ChatFile.mediaType(name),
    originalUri = toURI().toString(), size = length(),
)

private fun Transferable.files(): List<File> = if (isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
    (getTransferData(DataFlavor.javaFileListFlavor) as List<*>).filterIsInstance<File>()
} else emptyList()

private fun Image.chatFile(): ChatFile {
    val buffered = BufferedImage(getWidth(null), getHeight(null), BufferedImage.TYPE_INT_ARGB)
    val graphics = buffered.createGraphics()
    try { graphics.drawImage(this, 0, 0, null) } finally { graphics.dispose() }
    val bytes = ByteArrayOutputStream().use { check(ImageIO.write(buffered, "png", it)); it.toByteArray() }
    return ChatFile(UUID.randomUUID().toString(), "Clipboard.png", "image/png", bytes)
}

private fun chooseFiles(name: String? = null): List<File> {
    val dialog = FileDialog(null as Frame?, "", if (name == null) FileDialog.LOAD else FileDialog.SAVE)
    try {
        dialog.isMultipleMode = name == null
        if (name != null) dialog.file = name
        dialog.isVisible = true
        return dialog.files.toList()
    } finally { dialog.dispose() }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun rememberChatFileAccess(): ChatFileAccess = remember {
    // Keep local capabilities local. A URI in an untrusted message is never a filesystem grant.
    val selected = mutableMapOf<String, File>()
    suspend fun importFiles(files: List<File>): List<ChatFile> {
        val entries = withContext(Dispatchers.IO) {
            files.filter { it.isFile }.map { it.chatFile() to it }
        }
        entries.forEach { (item, source) -> selected[item.id] = source }
        return entries.map { it.first }
    }
    suspend fun read(file: ChatFile): ByteArray {
        file.bytes?.let { return it }
        val source = checkNotNull(selected[file.id])
        return withContext(Dispatchers.IO) { source.readBytes() }
    }
    ChatFileAccess(
        pick = { importFiles(chooseFiles()) },
        read = ::read,
        save = { file ->
            chooseFiles(file.name.substringAfterLast('/').substringAfterLast('\\')).firstOrNull()?.let { target ->
                val bytes = read(file)
                withContext(Dispatchers.IO) { target.writeBytes(bytes) }
            }
        },
        reveal = if (Desktop.isDesktopSupported()) ({ file ->
            val local = checkNotNull(selected[file.id])
            val desktop = Desktop.getDesktop()
            if (desktop.isSupported(Desktop.Action.BROWSE_FILE_DIR)) desktop.browseFileDirectory(local)
            else desktop.open(local.parentFile)
        }) else null,
        copy = { file ->
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            val local = selected[file.id]
            if (local != null || file.image) {
                val flavor = if (local != null) DataFlavor.javaFileListFlavor else DataFlavor.imageFlavor
                val value: Any = if (local != null) listOf(local) else checkNotNull(ImageIO.read(read(file).inputStream()))
                clipboard.setContents(object : Transferable {
                    override fun getTransferDataFlavors() = arrayOf(flavor)
                    override fun isDataFlavorSupported(query: DataFlavor) = query == flavor
                    override fun getTransferData(query: DataFlavor): Any {
                        if (!isDataFlavorSupported(query)) throw java.awt.datatransfer.UnsupportedFlavorException(query)
                        return value
                    }
                }, null)
            } else clipboard.setContents(StringSelection(if (file.text) read(file).decodeToString() else file.name), null)
        },
        paste = {
            val data = Toolkit.getDefaultToolkit().systemClipboard.getContents(null)
            when {
                data == null -> emptyList()
                data.isDataFlavorSupported(DataFlavor.javaFileListFlavor) -> importFiles(data.files())
                data.isDataFlavorSupported(DataFlavor.imageFlavor) -> {
                    val image = data.getTransferData(DataFlavor.imageFlavor) as Image
                    listOf(withContext(Dispatchers.IO) { image.chatFile() })
                }
                else -> emptyList()
            }
        },
        dropTarget = { onFiles ->
            val callback = rememberUpdatedState(onFiles)
            val scope = rememberCoroutineScope()
            val target = remember {
                object : DragAndDropTarget {
                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        val files = runCatching { event.awtTransferable.files() }.getOrNull().orEmpty()
                        if (files.isEmpty()) return false
                        scope.launch { callback.value(importFiles(files)) }
                        // Never authorize removal from the drag source.
                        return event.action != DragAndDropTransferAction.Move
                    }
                }
            }
            Modifier.dragAndDropTarget(
                shouldStartDragAndDrop = { it.awtTransferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor) },
                target = target,
            )
        },
    )
}

internal actual suspend fun deflateImageEditorScanlines(scanlines: ByteArray): ByteArray =
    ByteArrayOutputStream().use { output ->
        java.util.zip.DeflaterOutputStream(output).use { it.write(scanlines) }
        output.toByteArray()
    }
