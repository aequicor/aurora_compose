import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm()
    js {
        browser()
        binaries.executable()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }
    android {
        namespace = "ru.aequicor.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        commonMain.dependencies {
            implementation(libs.markdown)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.animation)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(libs.jna)
        }
        jsMain.dependencies {
            implementation(libs.wrappers.browser)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// Nested groups mirror their Kotlin package. The leaf alone defines the public
// catalog ID and the resource path, so moving a page never breaks saved links.
val kitRoot = file("uikit")
fun File.catalogId() = name.replace('_', '-')
fun File.catalogPath() = relativeTo(kitRoot).invariantSeparatorsPath.substringAfter('/')
fun entryFolders(parent: File): List<File> {
    val children = parent.listFiles().orEmpty().filter { it.isDirectory && !it.isHidden }
    // Stop at the page root, including incomplete entries so they fail validation.
    if (children.isEmpty() || children.any { it.name in setOf("docs", "assets", "strings") ||
                it.name.endsWith("Main") || it.name.endsWith("Test") }) return listOf(parent)
    return children.flatMap(::entryFolders)
}
val kitEntries = kitRoot.listFiles().orEmpty().filter { it.isDirectory && !it.isHidden }
    .flatMap { section -> section.listFiles().orEmpty().filter { it.isDirectory && !it.isHidden } }
    .flatMap(::entryFolders)
    .sortedBy { it.catalogId() }

// Generate strongly typed keys for both Compose and non-Compose clients (catalog search).
// A missing translation must fail the build, even for a page that is never opened.
abstract class GenerateAuroraStrings : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val bundles: ConfigurableFileCollection
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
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
                    require(key.matches(Regex("[A-Z][A-Za-z0-9]*")) && value.isNotBlank() &&
                        !value.startsWith("TODO_") && values.put(key, value) == null) {
                        "$file:${index + 1} invalid or duplicate string $key"
                    }
                }
                file.nameWithoutExtension to values
            }
            require(translations.keys == languages.toSet()) { "$directory requires $languages" }
            for (key in translations.values.flatMap { it.keys }.toSet()) {
                val values = languages.map { language ->
                    requireNotNull(translations.getValue(language)[key]) { "$directory/$language.properties missing $key" }
                }
                require(values.map { text -> placeholder.findAll(text).map { it.value }.toSet() }.distinct().size == 1) {
                    "$directory inconsistent placeholders for $key"
                }
                require(keys.put(key, values) == null) { "Duplicate Aurora string $key in $directory" }
            }
        }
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
                |package ru.aequicor.uikit.tokens
                |
                |enum class AuroraStrings : LocalizedString {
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

val generateAuroraStrings = tasks.register<GenerateAuroraStrings>("generateAuroraStrings") {
    bundles.from(fileTree("src/commonMain") { include("strings/*.properties") })
    bundles.from(fileTree("uikit") { include("**/strings/*.properties") })
    output.set(layout.buildDirectory.dir("generated/aurora/strings"))
}
kotlin.sourceSets.getByName("commonMain").generatedKotlin.srcDir(generateAuroraStrings)

// The examples are ordinary composable functions. Expose their bodies as localized
// Kotlin snippets, so the documentation never needs a second copy of the implementation.
abstract class GenerateUsageExamples : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val declaration = Regex("""(?ms)^@Composable\ninternal fun (\w+)\(\) \{\n(.*?)^\}""")
        val localized = Regex("""\bAuroraStrings\.(\w+)\.text\b""")
        // Match only explicit, single-line state bindings. Leave private state (e.g. passwords) alone.
        val binding = Regex("""([ \t]*var (\w+) by remember(?:\(.*?\))? \{ mutable(?:Int)?StateOf(?:<.*?>)?\()(.*)(\) \})\.forCode\("(\w+)"\)""")
        fun escape(value: String) = value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")
        fun sourceText(value: String) = localized.replace(escape(value)) {
            "\${AuroraStrings.${it.groupValues[1]}.text.kotlinLiteral()}"
        }
        val examples = sortedMapOf<String, String>()
        for (file in sources.files) {
            val source = file.readLines().joinToString("\n")
            val pkg = source.lineSequence().first { it.startsWith("package ") }.removePrefix("package ").trim()
            val matches = declaration.findAll(source).toList()
            require(matches.isNotEmpty()) { "No standalone composable examples in $file" }
            for (match in matches) {
                val (name, body) = match.destructured
                val bindings = mutableSetOf<String>()
                val code = body.trimIndent().lines().joinToString("\\n") { line ->
                    if (".forCode(" !in line) return@joinToString sourceText(line)
                    val state = requireNotNull(binding.matchEntire(line)) { "Invalid binding in $name: $line" }
                    val (prefix, key, initial, suffix, registered) = state.destructured
                    require(key == registered && bindings.add(key)) { "Invalid or duplicate binding $registered in $name" }
                    sourceText(prefix) + "\${values.literal(\"$key\") ?: \"${sourceText(initial)}\"}" + sourceText(suffix)
                }
                require(name !in examples) { "Duplicate usage example $name in $file" }
                examples[name] = "    val $name = UsageExample({ $pkg.$name() }, { values -> \"$code\" })"
            }
        }
        output.file("UsageExamples.kt").get().asFile.apply {
            parentFile.mkdirs()
            writeText("""
                |package ru.aequicor.uikit.gallery
                |
                |import ru.aequicor.uikit.tokens.AuroraStrings
                |
                |internal object UsageExamples {
                |${examples.values.joinToString("\n")}
                |}
            """.trimMargin())
        }
    }
}

val generateUsageExamples = tasks.register<GenerateUsageExamples>("generateUsageExamples") {
    sources.from(fileTree("uikit") { include("components/**/docs/Examples.kt") })
    output.set(layout.buildDirectory.dir("generated/aurora/usage"))
}
kotlin.sourceSets.getByName("commonMain").generatedKotlin.srcDir(generateUsageExamples)

// Only explicitly published project skills belong in the distributable UI kit.
val uiSkills = rootProject.file("skills").listFiles().orEmpty()
    .map { it.resolve("SKILL.md") }
    .filter { file ->
        if (!file.isFile) return@filter false
        val lines = file.readLines()
        lines.firstOrNull() == "---" && lines.drop(1).takeWhile { it != "---" }
            .any { it.trim() == "aurora-ui: \"true\"" }
    }
    .sortedBy { it.parentFile.name }
    .onEach { require(it.parentFile.name.matches(Regex("[a-z][a-z0-9-]*"))) }

abstract class GenerateCatalog : DefaultTask() {
    @get:Input abstract val skillIds: ListProperty<String>
    @get:Input abstract val pagePaths: ListProperty<String>
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val entries = pagePaths.get().joinToString("\n") { path ->
            val id = path.substringAfterLast('/').replace('_', '-')
            val pkg = path.replace('/', '.').replace('-', '_')
            "    ru.aequicor.uikit.pages.$pkg.page.register(\"$id\"),"
        }
        val skills = skillIds.get().joinToString { "\"$it\"" }
        output.file("AuroraIndex.kt").get().asFile.apply {
            parentFile.mkdirs()
            writeText("""
                |package ru.aequicor.uikit.gallery
                |
                |internal val projectSkillIds = listOf<String>($skills)
                |
                |internal fun generatedPages(): List<ComponentSpec> = listOf(
                |$entries
                |)
            """.trimMargin())
        }
    }
}

val seen = mutableSetOf<String>()
for (entry in kitEntries) {
    val segments = entry.catalogPath().split('/')
    val separator = if (segments.size > 1) "_" else "[-_]"
    val valid = Regex("[a-z][a-z0-9]*(${separator}[a-z0-9]+)*")
    require(segments.all { it.matches(valid) } && seen.add(entry.catalogId())) {
        "Duplicate or invalid Aurora ID: $entry"
    }
    require(entry.resolve("docs/Page.kt").isFile) { "Missing $entry/docs/Page.kt" }
    kotlin.sourceSets.getByName("commonMain").kotlin.srcDir(entry.resolve("docs"))
    for (name in listOf("commonMain", "commonTest", "androidMain", "jvmMain", "jsMain", "wasmJsMain")) {
        kotlin.sourceSets.getByName(name).kotlin.srcDir(entry.resolve(name))
    }
}
// The default hierarchy creates webMain after the target-specific source sets.
kotlin.sourceSets.matching { it.name == "webMain" }.configureEach {
    kotlin.srcDirs(kitEntries.map { it.resolve("webMain") })
}
val generateAuroraCatalog = tasks.register<GenerateCatalog>("generateAuroraCatalog") {
    pagePaths.set(kitEntries.map { it.catalogPath() })
    skillIds.set(uiSkills.map { it.parentFile.name })
    output.set(layout.buildDirectory.dir("generated/aurora/catalog"))
}
kotlin.sourceSets.getByName("commonMain").generatedKotlin.srcDir(generateAuroraCatalog)

val collectAuroraAssets = tasks.register<Sync>("collectAuroraAssets") {
    from("src/commonMain/composeResources")
    for (skill in uiSkills) {
        from(skill) { into("files/skills/${skill.parentFile.name}") }
    }
    for (entry in kitEntries) {
        from(entry.resolve("assets")) { into("files/kit/${entry.catalogId()}") }
    }
    into(layout.buildDirectory.dir("generated/aurora/assets"))
}
compose.resources {
    customDirectory("commonMain", layout.dir(collectAuroraAssets.map { it.destinationDir }))
}

tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach {
    // ApiDefaultsTest checks source expressions, including defaults that compile to identical bytecode.
    inputs.files(fileTree("uikit") { include("**/commonMain/**/*.kt") })
        .withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("src/commonMain/kotlin/ru/aequicor/uikit/theme/AuroraTheme.kt")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(layout.buildDirectory.file("aurora/tokens.tsv"))
}

// Keep architecture checks available to agents and ordinary Gradle verification.
val checkAuroraPages = tasks.register<Exec>("checkAuroraPages") {
    group = "verification"
    description = "Check page folders, recordings and the Motion dependency boundary"
    workingDir(rootDir)
    commandLine("python3", "scripts/catalog.py", "check")
}
tasks.named("check") { dependsOn(checkAuroraPages) }
