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
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        commonMain.dependencies {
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

// One directory per catalog entry. Only directory names participate in discovery;
// Compose authors keep normal Kotlin symbols and compile-time type checks.
val kitEntries = file("uikit").listFiles().orEmpty()
    .filter { it.isDirectory && !it.isHidden }
    .flatMap { section -> section.listFiles().orEmpty().filter { it.isDirectory && !it.isHidden } }
    .sortedBy { it.name }

abstract class GenerateCatalog : DefaultTask() {
    @get:Input abstract val ids: ListProperty<String>
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val entries = ids.get().joinToString("\n") { id ->
            val pkg = id.replace('-', '_')
            "    ru.aequicor.uikit.pages.$pkg.page.register(\"$id\"),"
        }
        output.file("AuroraIndex.kt").get().asFile.apply {
            parentFile.mkdirs()
            writeText("""
                |package ru.aequicor.uikit.gallery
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
    require(entry.name.matches(Regex("[a-z][a-z0-9]*(-[a-z0-9]+)*")) && seen.add(entry.name)) {
        "Duplicate or invalid Aurora ID: $entry"
    }
    require(entry.resolve("docs/Page.kt").isFile) { "Missing $entry/docs/Page.kt" }
    kotlin.sourceSets.getByName("commonMain").kotlin.srcDir(entry.resolve("docs"))
    for (name in listOf("commonMain", "commonTest", "androidMain", "jvmMain", "jsMain", "wasmJsMain")) {
        kotlin.sourceSets.getByName(name).kotlin.srcDir(entry.resolve(name))
    }
}
val generateAuroraCatalog = tasks.register<GenerateCatalog>("generateAuroraCatalog") {
    ids.set(kitEntries.map { it.name })
    output.set(layout.buildDirectory.dir("generated/aurora/catalog"))
}
kotlin.sourceSets.getByName("commonMain").generatedKotlin.srcDir(generateAuroraCatalog)

val collectAuroraAssets = tasks.register<Sync>("collectAuroraAssets") {
    from("src/commonMain/composeResources")
    for (entry in kitEntries) {
        from(entry.resolve("assets")) { into("files/kit/${entry.name}") }
    }
    into(layout.buildDirectory.dir("generated/aurora/assets"))
}
compose.resources {
    customDirectory("commonMain", layout.dir(collectAuroraAssets.map { it.destinationDir }))
}

tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach {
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
