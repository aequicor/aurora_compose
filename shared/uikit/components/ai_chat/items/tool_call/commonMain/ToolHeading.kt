package ru.aequicor.uikit.components.ai_chat.items

import ru.aequicor.uikit.chat.ToolKind
import ru.aequicor.uikit.tokens.GalleryLanguage

// A stored title can outlive a language change. Use the same translations
// as the row and recognise an ACP spelling even in a localized conversation.
private val namesByKind = ToolKind.entries.associateWith { kind ->
    lazy {
        val name = kind.callAppearance().second
        buildSet {
            add(kind.acp)
            add(kind.acp.replace('_', ' '))
            if (kind == ToolKind.SwitchMode) add(kind.name)
            GalleryLanguage.entries.forEach { add(name.resolve(it)) }
        }.filter { it.isNotBlank() }.sortedByDescending { it.length }
    }
}

private fun Char.isLabelSeparator() = this == ':' || this == '·' || this == '•' ||
    this == '—' || this == '–' || this == '|'

// A hyphen inside a file name, a slash, a dot and an underscore are not word
// boundaries here. "delete-cache.kt", "read/me" and "read.md" are file names.
private fun String.matchesOperationAt(offset: Int, name: String): Boolean {
    if (name.isBlank() || !startsWith(name, offset, ignoreCase = true)) return false
    val next = getOrNull(offset + name.length) ?: return true
    return next.isWhitespace() || next.isLabelSeparator()
}

private fun String.operationLength(offset: Int, operation: String, kind: ToolKind): Int {
    val known = namesByKind.getValue(kind).value.firstOrNull { matchesOperationAt(offset, it) }?.length ?: 0
    return if (operation.length > known && matchesOperationAt(offset, operation)) operation.length else known
}

private fun String.skipSeparator(offset: Int): Int {
    var start = offset
    while (start < length && this[start].isWhitespace()) start++
    if (start < length && (this[start].isLabelSeparator() ||
            this[start] == '-' && getOrNull(start + 1)?.isWhitespace() == true)) {
        start++
        while (start < length && this[start].isWhitespace()) start++
    }
    return start
}

/** Return the target of an operation label. Never use this to parse a shell command. */
internal fun labelWithoutOperation(title: String, operation: String, kind: ToolKind): String {
    val text = title.trim()
    var start = 0
    while (start < text.length) {
        val length = text.operationLength(start, operation, kind)
        if (length == 0) break
        start = text.skipSeparator(start + length)
    }
    return text.substring(start)
}

internal fun String.includesOperation(operation: String, kind: ToolKind): Boolean {
    for (i in indices) {
        if (i > 0 && !this[i - 1].isWhitespace() && !this[i - 1].isLabelSeparator()) continue
        if (!this[i].isLetter() || operationLength(i, operation, kind) == 0) continue
        return true
    }
    return false
}

/** Preserve a single supplied prefix verbatim. For a repeated label use one
 * localized prefix followed by the target. Do not alter the original event. */
internal fun String.compactOperation(operation: String, kind: ToolKind): String {
    val value = trim()
    val length = value.operationLength(0, operation, kind)
    if (length == 0) return value
    val next = value.skipSeparator(length)
    if (next == value.length) return operation
    if (value.operationLength(next, operation, kind) == 0) return value
    return labelWithoutOperation(value, operation, kind).ifEmpty { operation }
}
