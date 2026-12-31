package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@AuroraInternalApi
actual fun ImageBitmap.encodeChatPng(): ByteArray = ByteArrayOutputStream().use {
    check(asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it))
    it.toByteArray()
}

private class FileGrants {
    val selected = mutableMapOf<String, Uri>()
    var picking: CompletableDeferred<List<Uri>>? = null
    var saving: CompletableDeferred<Uri?>? = null
}

@Composable
actual fun rememberChatFileAccess(): ChatFileAccess {
    val context = LocalContext.current
    val grants = remember { FileGrants() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        grants.picking?.complete(it)
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) {
        grants.saving?.complete(it)
    }
    DisposableEffect(grants) {
        onDispose {
            grants.picking?.cancel()
            grants.saving?.cancel()
        }
    }
    return remember(context, grants) {
        val resolver = context.contentResolver
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        suspend fun load(uris: List<Uri>): List<ChatFile> {
            val items = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    // Get metadata first. Read one selected document at a time in its own
                    // review dialog so a revoked grant cannot discard the rest of a batch.
                    val metadata = runCatching {
                        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                            ?.use { cursor ->
                                if (cursor.moveToFirst()) cursor.getString(0) to
                                    (if (cursor.isNull(1)) null else cursor.getLong(1)) else null
                            }
                    }.getOrNull()
                    val name = metadata?.first ?: uri.lastPathSegment?.substringAfterLast('/') ?: "File"
                    val type = runCatching { resolver.getType(uri) }.getOrNull() ?: ChatFile.mediaType(name)
                    val file = ChatFile(
                        UUID.randomUUID().toString(), name, type,
                        size = metadata?.second, originalUri = uri.toString(),
                    )
                    file to uri
                }
            }
            items.forEach { (file, uri) -> grants.selected[file.id] = uri }
            return items.map { it.first }
        }
        suspend fun read(file: ChatFile): ByteArray {
            file.bytes?.let { return it }
            val granted = checkNotNull(grants.selected[file.id])
            return withContext(Dispatchers.IO) { checkNotNull(resolver.openInputStream(granted)).use { it.readBytes() } }
        }
        ChatFileAccess(
            pick = {
                val request = CompletableDeferred<List<Uri>>()
                check(grants.picking == null)
                grants.picking = request
                val uris = try {
                    picker.launch(arrayOf("*/*"))
                    request.await()
                } finally { grants.picking = null }
                load(uris)
            },
            read = ::read,
            save = { file ->
                val bytes = read(file)
                val request = CompletableDeferred<Uri?>()
                check(grants.saving == null)
                grants.saving = request
                val uri = try {
                    saver.launch(file.name)
                    request.await()
                } finally { grants.saving = null }
                if (uri != null) withContext(Dispatchers.IO) {
                    checkNotNull(resolver.openOutputStream(uri)).use { it.write(bytes) }
                }
            },
            paste = {
                val data = clipboard.primaryClip
                val uris = if (data == null) emptyList() else (0 until data.itemCount).mapNotNull {
                    data.getItemAt(it).uri?.takeIf { item -> item.scheme == "content" }
                }
                load(uris)
            },
            copy = { file ->
                val uri = grants.selected[file.id]
                clipboard.setPrimaryClip(if (uri != null) ClipData.newUri(resolver, file.name, uri)
                    else ClipData.newPlainText(file.name, if (file.text) file.bytes?.decodeToString() ?: file.name else file.name))
            },
        )
    }
}

internal actual suspend fun deflateImageEditorScanlines(scanlines: ByteArray): ByteArray =
    ByteArrayOutputStream().use { output ->
        java.util.zip.DeflaterOutputStream(output).use { it.write(scanlines) }
        output.toByteArray()
    }
