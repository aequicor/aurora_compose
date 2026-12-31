// Generate strongly typed keys for both Compose and non-Compose clients (catalog search).
// A missing translation must fail the build, even for a page that is never opened.
abstract class GenerateAuroraStrings : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val bundles: ConfigurableFileCollection
    @get:Input abstract val namespace: Property<String>
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val runtimeSources: ConfigurableFileCollection
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val publicCatalog = namespace.get() == "ru.aequicor.uikit.tokens"
        val requested = sortedSetOf<String>()
        if (!publicCatalog) {
            // Resolve explicit imports and aliases (e.g. "as S") separately for each source.
            val directive = Regex("""(?m)^import ${Regex.escape(namespace.get())}\.AuroraStrings(?: as (\w+))?$""")
            for (file in runtimeSources.files.filter { it.extension == "kt" }) {
                val code = file.readText()
                val alias = directive.find(code)?.groupValues?.get(1)?.ifEmpty { "AuroraStrings" } ?: continue
                Regex("""\b$alias\.([A-Z]\w*)\b""").findAll(code).mapTo(requested) { it.groupValues[1] }
            }
            if (requested.isEmpty()) {
                output.file("AuroraStrings.kt").get().asFile.delete()
                return
            }
        }
        val languages = listOf("ru", "en", "es", "fr", "de", "pt")
        val placeholder = Regex("""\{[a-zA-Z][a-zA-Z0-9]*}""")
        val keys = sortedMapOf<String, List<String>>()
        for ((directory, files) in bundles.files.groupBy { it.parentFile }) {
            val translations = files.associate { file ->
                val values = linkedMapOf<String, String>()
                file.readLines().forEachIndexed { index, line ->
                    if (line.isBlank() || line.startsWith("#")) return@forEachIndexed
                    val key = line.substringBefore('=')
                    val value = line.substringAfter('=', "")
                    if (!publicCatalog && key !in requested) return@forEachIndexed
                    require(key.matches(Regex("[A-Z][A-Za-z0-9]*")) && value.isNotBlank() &&
                        !value.startsWith("TODO_") && values.put(key, value) == null) {
                        "$file:${index + 1} invalid or duplicate string $key"
                    }
                }
                file.nameWithoutExtension to values
            }
            require(translations.keys == languages.toSet()) { "$directory requires $languages" }
            for (key in translations.values.flatMap { it.keys }.toSet()) {
                if (!publicCatalog && key !in requested) continue
                val values = languages.map { language ->
                    requireNotNull(translations.getValue(language)[key]) { "$directory/$language.properties missing $key" }
                }
                require(values.map { text -> placeholder.findAll(text).map { it.value }.toSet() }.distinct().size == 1) {
                    "$directory inconsistent placeholders for $key"
                }
                require(keys.put(key, values) == null) { "Duplicate Aurora string $key in $directory" }
            }
        }
        require(keys.keys.containsAll(requested)) { "Unknown Aurora strings: ${requested - keys.keys}" }
        fun quote(text: String) = "\"" + text.replace("\\", "\\\\").replace("\\\\n", "\\n")
            .replace("\"", "\\\"").replace("$", "\\$") + "\""
        // An enum initializer that also constructs six strings per entry can
        // exhaust the Wasm optimizer. Keep names/ordinals stable and initialize
        // the translations in small independent objects on first access.
        val batchSize = 48
        val batches = keys.values.chunked(batchSize)
        val entries = keys.keys.joinToString(",\n") { "    $it" }
        val cases = batches.indices.joinToString("\n") { index ->
            "        $index -> StringBatch$index.values[ordinal % $batchSize]"
        }
        val tables = batches.mapIndexed { index, rows ->
            val fields = rows.joinToString(",\n") { row ->
                val cells = languages.zip(row).joinToString { (code, value) -> "$code = ${quote(value)}" }
                "        Translations($cells)"
            }
            "private object StringBatch$index {\n    val values = arrayOf(\n$fields,\n    )\n}"
        }.joinToString("\n\n")
        output.file("AuroraStrings.kt").get().asFile.apply {
            parentFile.mkdirs()
            writeText("""
                |package ${namespace.get()}
                |
                |import ru.aequicor.uikit.tokens.GalleryLanguage
                |import ru.aequicor.uikit.tokens.LocalizedString
                |import ru.aequicor.uikit.tokens.Translations
                |
                |${if (publicCatalog) "" else "internal "}enum class AuroraStrings : LocalizedString {
                |$entries;
                |
                |    override fun resolve(language: GalleryLanguage): String = when (ordinal / $batchSize) {
                |$cases
                |        else -> error("Unmapped translation " + name)
                |    }.resolve(language)
                |}
                |
                |$tables
            """.trimMargin())
        }
    }
}


val sharedRoot = extra["auroraShared"] as File
val librarySources = extra.properties["auroraSources"] as? FileCollection
val stringNamespace = if (librarySources == null) "ru.aequicor.uikit.tokens"
    else "ru.aequicor.uikit.i18n.${project.name.replace('-', '_')}"
tasks.register<GenerateAuroraStrings>("generateAuroraStrings") {
    namespace.set(stringNamespace)
    if (librarySources != null) runtimeSources.from(librarySources)
    bundles.from(fileTree(sharedRoot.resolve("src/commonMain")) { include("strings/*.properties") })
    bundles.from(fileTree(sharedRoot.resolve("uikit")) { include("**/strings/*.properties") })
    output.set(layout.buildDirectory.dir("generated/aurora/strings"))
}
