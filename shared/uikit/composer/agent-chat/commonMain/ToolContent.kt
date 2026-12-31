package ru.aequicor.uikit.chat

import ru.aequicor.uikit.tokens.AuroraInternalApi

/** Ordered, display-ready output. A block can span many items in the transcript. */
sealed class ToolContent {
    // Index lazily on first disclosure. Hidden results never allocate a row table.
    private val index = lazy { ToolSlices(source, this is Markdown) }
    internal val source: CharSequence get() = if (this is Console) buffer else body
    internal val indexed: Boolean get() = index.isInitialized()
    internal open val slices: ToolSlices get() = index.value

    data class Text(val text: String, val path: String? = null) : ToolContent()
    data class Code(val text: String, val language: String = "", val path: String? = null) : ToolContent()
    data class Markdown(val text: String, val path: String? = null) : ToolContent()
    data class Diff(val text: String, val path: String? = null) : ToolContent() {
        internal val changes by lazy { ToolDiff(this) }
    }
    class Console private constructor(
        val command: String,
        internal val buffer: ConsoleBuffer,
        val workingDirectory: String?,
        val exitCode: Int?,
    ) : ToolContent() {
        constructor(
            command: String, output: String = "", workingDirectory: String? = null, exitCode: Int? = null,
        ) : this(command, ConsoleBuffer(output), workingDirectory, exitCode)

        /** Materialize the whole transcript only for explicit consumers such as Copy. */
        val output: String get() = buffer.toString()
        private var appended: ToolSlices? = null
        internal override val slices: ToolSlices get() = appended ?: super.slices

        fun copy(
            command: String = this.command, output: String? = null,
            workingDirectory: String? = this.workingDirectory, exitCode: Int? = this.exitCode,
        ): Console = Console(command, output?.let(::ConsoleBuffer) ?: buffer, workingDirectory, exitCode)

        override fun equals(other: Any?): Boolean = this === other || other is Console &&
            command == other.command && workingDirectory == other.workingDirectory && exitCode == other.exitCode &&
            (buffer === other.buffer || (buffer.length == other.buffer.length && output == other.output))

        // Transcript revisions usually differ in length. Avoid hashing megabytes on the UI thread.
        override fun hashCode(): Int = ((command.hashCode() * 31 + workingDirectory.hashCode()) * 31 +
            exitCode.hashCode()) * 31 + buffer.length

        fun appendOutput(delta: String): Console {
            if (delta.isEmpty()) return this
            val next = Console(command, buffer.append(delta), workingDirectory, exitCode)
            if (appended != null || indexed) next.appended = ToolSlices(next.buffer, false, slices)
            return next
        }
    }
    data class Image(val file: ChatFile) : ToolContent()
    data class File(val file: ChatFile) : ToolContent()
}

@AuroraInternalApi
val ToolContent.body: String get() = when (this) {
    is ToolContent.Text -> text
    is ToolContent.Code -> text
    is ToolContent.Diff -> text
    is ToolContent.Markdown -> text
    is ToolContent.Console -> output
    is ToolContent.Image, is ToolContent.File -> ""
}

internal val ToolContent.format: OutputKind get() = when (this) {
    is ToolContent.Code, is ToolContent.Console -> OutputKind.Code
    is ToolContent.Diff -> OutputKind.Diff
    is ToolContent.Markdown -> OutputKind.Markdown
    else -> OutputKind.Text
}

@AuroraInternalApi
val ToolEvent.thoughtText: String get() = content.singleOrNull()?.let {
    if (it is ToolContent.Markdown || it is ToolContent.Text) it.body else ""
} ?: content.asSequence().filter { it is ToolContent.Markdown || it is ToolContent.Text }
    .joinToString("\n") { it.body }
