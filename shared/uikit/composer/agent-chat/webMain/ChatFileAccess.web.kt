@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import kotlin.io.encoding.Base64
import kotlin.uuid.Uuid
import kotlinx.browser.document
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.impl.use
import org.w3c.dom.events.Event
import org.w3c.files.Blob

@AuroraInternalApi
actual fun ImageBitmap.encodeChatPng(): ByteArray =
    Image.makeFromBitmap(asSkiaBitmap()).use { image ->
        checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { it.bytes }
    }

// Only operate on files selected by the user. Keep the browser APIs in the user-activation turn.
private fun collectFiles(
    paste: Boolean,
    item: (String, String, Double, Blob) -> Unit,
    done: (Boolean) -> Unit,
): Unit = js("""
    (function () {
        function consume(files) {
            Array.from(files).forEach(function (file) {
                item(file.name || 'Clipboard.png', file.type, file.size, file);
            });
            done(true);
        }
        if (paste) {
            navigator.clipboard.read().then(function (entries) {
                return Promise.all(entries.map(function (entry) {
                    const type = entry.types.find(function (t) { return t.indexOf('image/') === 0; });
                    return type ? entry.getType(type) : null;
                }));
            }).then(function (blobs) { return consume(blobs.filter(Boolean)); })
              .catch(function () { done(false); });
        } else {
            const input = document.createElement('input');
            input.type = 'file';
            input.multiple = true;
            input.onchange = () => consume(input.files);
            input.oncancel = () => done(true);
            input.click();
        }
    })()
""")

// Keep the File object local and defer the byte read until its own review page is visible.
private fun readBlob(blob: Blob, loaded: (String) -> Unit, failed: () -> Unit): Unit = js("""
    (function () {
        const reader = new FileReader();
        reader.onerror = failed;
        reader.onabort = failed;
        reader.onload = () => loaded(reader.result.split(',')[1]);
        reader.readAsDataURL(blob);
    })()
""")

private fun fileDrop(
    event: Event, accepts: (Float, Float) -> Boolean, item: (String, String, Double, Blob) -> Unit,
): Unit = js("""
    (function () {
        const transfer = event.dataTransfer;
        if (event.defaultPrevented || !transfer || !Array.from(transfer.types).includes('Files')) return;
        if (!accepts(event.clientX, event.clientY)) return;
        event.preventDefault();
        // Compose's global dragover handler would otherwise advertise a move to the source.
        event.stopPropagation();
        transfer.dropEffect = 'copy';
        if (event.type === 'drop') {
            Array.from(transfer.files).forEach(file => item(file.name, file.type, file.size, file));
        }
    })()
""")

@Composable
private fun fileDropTarget(
    selected: (String, String, Double, Blob) -> ChatFile,
    onFiles: (List<ChatFile>) -> Unit,
): Modifier {
    val density = LocalDensity.current.density
    val deliver = rememberUpdatedState(onFiles)
    val area = remember { mutableStateOf(Rect.Zero) }
    DisposableEffect(density, selected) {
        val listener: (Event) -> Unit = { event ->
            val files = mutableListOf<ChatFile>()
            fileDrop(event, { x, y -> area.value.contains(Offset(x * density, y * density)) }) { name, mime, size, blob ->
                files += selected(name, mime, size, blob)
            }
            if (files.isNotEmpty()) deliver.value(files)
        }
        document.addEventListener("dragover", listener, true)
        document.addEventListener("drop", listener, true)
        onDispose {
            document.removeEventListener("dragover", listener, true)
            document.removeEventListener("drop", listener, true)
        }
    }
    return Modifier.onGloballyPositioned { area.value = it.boundsInWindow() }
}

private fun download(name: String, mime: String, content: String): Unit = js("""
    (function () {
        const bytes = Uint8Array.from(atob(content), c => c.charCodeAt(0));
        const url = URL.createObjectURL(new Blob([bytes], { type: mime }));
        const link = document.createElement('a');
        link.href = url;
        link.download = name;
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 30000);
    })()
""")

private fun canPaste(): Boolean = js("!!(navigator.clipboard && navigator.clipboard.read)")

@Composable
actual fun rememberChatFileAccess(): ChatFileAccess = remember {
    val selected = mutableMapOf<String, Blob>()
    fun select(name: String, mime: String, size: Double, blob: Blob): ChatFile {
        val id = Uuid.random().toString()
        selected[id] = blob
        return ChatFile(id, name, mime.ifBlank { ChatFile.mediaType(name) }, size = size.toLong())
    }
    suspend fun receive(paste: Boolean): List<ChatFile> {
        val files = mutableListOf<ChatFile>()
        val done = CompletableDeferred<Boolean>()
        collectFiles(paste, { name, mime, size, blob -> files += select(name, mime, size, blob) },
            { done.complete(it) })
        check(done.await())
        return files
    }
    suspend fun read(file: ChatFile): ByteArray {
        file.bytes?.let { return it }
        val blob = checkNotNull(selected[file.id])
        val result = CompletableDeferred<String?>()
        readBlob(blob, { result.complete(it) }, { result.complete(null) })
        return try {
            val bytes = Base64.decode(checkNotNull(result.await()))
            selected.remove(file.id)
            bytes
        } catch (cancelled: CancellationException) {
            selected.remove(file.id)
            throw cancelled
        }
    }
    ChatFileAccess(
        pick = { receive(false) },
        read = ::read,
        save = { file -> download(file.name, file.mime, Base64.encode(read(file))) },
        paste = if (canPaste()) ({ receive(true) }) else null,
        dropTarget = { onFiles -> fileDropTarget(::select, onFiles) },
    )
}

private fun compress(content: String, success: (String) -> Unit, failure: () -> Unit): Unit = js("""
    (function () {
        try {
            const bytes = Uint8Array.from(atob(content), c => c.charCodeAt(0));
            const stream = new Blob([bytes]).stream().pipeThrough(new CompressionStream("deflate"));
            new Response(stream).blob().then(function (blob) {
                const reader = new FileReader();
                reader.onerror = failure;
                reader.onload = function () { success(reader.result.split(',')[1]); };
                reader.readAsDataURL(blob);
            }).catch(failure);
        } catch (error) { failure(); }
    })()
""")

internal actual suspend fun deflateImageEditorScanlines(scanlines: ByteArray): ByteArray {
    val output = CompletableDeferred<String?>()
    compress(Base64.encode(scanlines), { output.complete(it) }, { output.complete(null) })
    return Base64.decode(checkNotNull(output.await()))
}
