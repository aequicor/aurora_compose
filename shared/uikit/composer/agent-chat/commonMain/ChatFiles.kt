package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap

data class ImageMark(val x: Int, val y: Int, val name: String, val description: String = "")

enum class FileIssue { Name, Extension, Type, Size, MissingLink }

data class ChatFile(
    val id: String,
    val name: String,
    val mime: String,
    val bytes: ByteArray? = null,
    val size: Long? = bytes?.size?.toLong(),
    val description: String = "",
    val preview: ImageBitmap? = null,
    val originalUri: String? = null,
    val deferred: Boolean = false,
    val marks: List<ImageMark> = emptyList(),
    /** Fraction 0..1, a negative value for indeterminate progress, null after preparation. */
    val progress: Float? = null,
    val error: String? = null,
    val retryAllowed: Boolean = false,
    val canLink: Boolean = originalUri != null,
    /** Disambiguates the same file ID appearing in two different messages. */
    val ownerMessageId: String? = null,
    val canEdit: Boolean = true,
    /** Opt in only after the host has resolved and authorized the content. */
    val displayInline: Boolean = false,
    /** Authorized HTML artifact path for matching a link, never fetched by the chat. */
    val htmlSourceUri: String? = null,
) {
    internal val normalizedMime = mime.substringBefore(';').trim().lowercase()
    // Some hosts provide a link by id. A blank URI, however, is never a usable source.
    internal val linkAvailable: Boolean get() = canLink && originalUri?.isBlank() != true
    // copy(bytes = ...) retains the old size. Never let stale metadata understate the payload.
    internal val effectiveSize: Long? get() = maxOf(size ?: -1L, bytes?.size?.toLong() ?: -1L).takeIf { it >= 0 }
    val image: Boolean get() = normalizedMime.startsWith("image/")
    val text: Boolean get() = !image && (normalizedMime.startsWith("text/") ||
        normalizedMime == "application/json" || normalizedMime == "application/xml" || normalizedMime == "application/javascript" ||
        name.substringAfterLast('.', "").lowercase() in textExtensions)
    val html: Boolean get() = normalizedMime == "text/html" || name.endsWith(".html", true) || name.endsWith(".htm", true)
    val markdown: Boolean get() = normalizedMime == "text/markdown" || name.endsWith(".md", true)

    fun requiresLink(caps: ChatCapabilities): Boolean =
        image && caps.inlineImageBytes?.let { (effectiveSize ?: 0L) > it } == true

    fun issue(caps: ChatCapabilities): FileIssue? {
        val fileName = name.trim()
        if (fileName.isEmpty() || fileName == "." || fileName == ".." ||
            fileName.any { it.isISOControl() || it == '/' || it == '\\' }) return FileIssue.Name
        val extension = fileName.substringAfterLast('.', "").lowercase()
        if (image && extension.isNotEmpty() && extensions[normalizedMime]?.contains(extension) == false) return FileIssue.Extension
        if (caps.allowedMimeTypes.isNotEmpty()) {
            val wildcard = normalizedMime.substringBefore('/') + "/*"
            val allowed = caps.allowedMimeTypes.any {
                it == mime || it.equals(normalizedMime, ignoreCase = true) || it.equals(wildcard, ignoreCase = true)
            }
            if (!allowed) return FileIssue.Type
        }
        if (caps.maxFileBytes?.let { (effectiveSize ?: 0L) > it } == true) return FileIssue.Size
        if ((deferred || requiresLink(caps)) && !(caps.allowDeferredReading && linkAvailable)) return FileIssue.MissingLink
        return null
    }

    internal fun prepare(caps: ChatCapabilities): ChatFile =
        copy(name = name.trim(), description = description.trim(), size = effectiveSize,
            deferred = deferred || requiresLink(caps))

    companion object {
        private val extensions = mapOf(
            "image/jpeg" to setOf("jpg", "jpeg"), "image/png" to setOf("png"),
            "image/gif" to setOf("gif"), "image/webp" to setOf("webp"), "image/bmp" to setOf("bmp"),
        )
        private val textExtensions = setOf("txt", "md", "mdx", "json", "xml", "html", "kt", "kts", "js", "ts",
            "py", "sh", "java", "yaml", "yml", "css", "csv", "diff", "patch", "log", "sql")

        fun mediaType(name: String): String {
            val ext = name.substringAfterLast('.', "").lowercase()
            return extensions.entries.firstOrNull { ext in it.value }?.key ?: when (ext) {
                "html", "htm" -> "text/html"
                "md" -> "text/markdown"
                "pdf" -> "application/pdf"
                in textExtensions -> "text/plain"
                else -> "application/octet-stream"
            }
        }
    }
}

/** Null operations are not advertised. Picker cancellation returns an empty list. */
data class ChatFileAccess(
    val pick: (suspend () -> List<ChatFile>)? = null,
    val read: (suspend (ChatFile) -> ByteArray)? = null,
    val save: (suspend (ChatFile) -> Unit)? = null,
    val reveal: (suspend (ChatFile) -> Unit)? = null,
    val copy: (suspend (ChatFile) -> Unit)? = null,
    val open: (suspend (ChatFile) -> Unit)? = null,
    val paste: (suspend () -> List<ChatFile>)? = null,
    val dropTarget: (@Composable (onFiles: (List<ChatFile>) -> Unit) -> Modifier)? = null,
    /** Release a temporary import abandoned before it was sent. Never invoked for history. */
    val discard: (suspend (ChatFile) -> Unit)? = null,
)

/** Opt into the system picker, clipboard and save dialogs supported by the current platform. */
@Composable
expect fun rememberChatFileAccess(): ChatFileAccess

@AuroraInternalApi
expect fun ImageBitmap.encodeChatPng(): ByteArray
