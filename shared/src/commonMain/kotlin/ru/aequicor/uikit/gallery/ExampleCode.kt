package ru.aequicor.uikit.gallery

/** Quote values, including translations, as ordinary Kotlin string literals. */
internal fun String.kotlinLiteral(): String = buildString {
    append('"')
    for (c in this@kotlinLiteral) when (c) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '$' -> append("\\\$")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (c.isISOControl() || c == '\u2028' || c == '\u2029') {
            append("\\u").append(c.code.toString(16).padStart(4, '0'))
        } else append(c)
    }
    append('"')
}

internal fun List<String>.kotlinList(): String = if (isEmpty()) "emptyList<String>()"
    else joinToString(prefix = "listOf(", postfix = ")") { it.kotlinLiteral() }

internal fun exampleColumn(calls: List<String>, gap: String = "Aurora.spacing.small"): String {
    if (calls.size == 1) return calls.single()
    return "Column(verticalArrangement = Arrangement.spacedBy($gap)) {\n" +
        calls.joinToString("\n") { it.prependIndent("    ") } + "\n}"
}
