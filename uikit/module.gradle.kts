import java.util.Properties
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

group = "ru.aequicor.aurora"
val module = project.name
val identifier = module.replace('-', '_')
val manifest = Properties().apply { file("module.properties").inputStream().use { load(it) } }
fun paths(key: String) = manifest.getProperty(key).orEmpty().split(" ").filter(String::isNotEmpty)
val shared = rootDir.resolve("../shared").canonicalFile
val kit = shared.resolve("uikit")
val pages = paths("groups").flatMap { group ->
    val root = kit.resolve(group)
    require(root.isDirectory) { "Unknown Aurora group $group" }
    root.walkTopDown().filter { it.isDirectory && it.resolve("docs/Page.kt").isFile }.toList()
}
val runtimeSources = objects.fileCollection()
runtimeSources.from(fileTree("src") { include("*Main/kotlin/**/*.kt") })

kotlin {
    compilerOptions { optIn.add("ru.aequicor.uikit.tokens.AuroraInternalApi") }
    jvm()
    js { browser() }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }
    android {
        namespace = "ru.aequicor.aurora.$identifier"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        androidResources { enable = true }
    }
    sourceSets {
        if (module == "core") {
            val api = if (libs.versions.composeMultiplatform.get().startsWith("1.12.")) "112" else "113"
            jvmMain.get().kotlin.srcDir("src/compose$api/kotlin")
        }
        commonMain.dependencies {
            paths("requires").forEach { api(project(":$it")) }
            if (module == "core") {
                api(libs.compose.runtime)
                api(libs.compose.foundation)
                api(libs.compose.ui)
                api(libs.compose.animation)
                api(libs.kotlinx.coroutinesCore)
            }
            implementation(libs.compose.material3)
            if (module == "core" || module == "ai-chat") implementation(libs.compose.components.resources)
            if (module == "ai-chat") implementation(libs.markdown)
        }
        if (module == "ai-chat") androidMain.dependencies { implementation(libs.androidx.activity.compose) }
        if (module == "core" || module == "fields-base") jsMain.dependencies { implementation(libs.wrappers.browser) }
        commonTest.dependencies { implementation(libs.kotlin.test) }
        // Keep the single source of truth in the catalog. No gallery source,
        // examples, desktopTest fixtures or documentation assets enter the library.
        matching { it.name.endsWith("Main") || it.name == "commonTest" }.configureEach {
            val setName = name
            // Android consumes physical Kotlin roots and does not preserve every
            // nested SourceDirectorySet filter. Select whole source folders only.
            val roots = pages.flatMap { page ->
                val dir = page.resolve(setName)
                if (setName != "commonMain" || paths("exclude").isEmpty()) listOf(dir)
                else dir.listFiles().orEmpty().filter { it.isDirectory && it.name !in paths("exclude") }
            }.toMutableList()
            if (setName == "commonMain") {
                roots += paths("motion").map { kit.resolve("motion/motion/commonMain/$it") }
            }
            kotlin.srcDirs(roots)
            if (setName.endsWith("Main")) runtimeSources.from(roots.map { dir ->
                fileTree(dir) { include("**/*.kt") }
            })
        }
    }
}

extra["auroraSources"] = runtimeSources
extra["auroraShared"] = shared
apply(from = rootDir.resolve("strings.gradle.kts"))
kotlin.sourceSets.commonMain.get().generatedKotlin.srcDir(tasks.named("generateAuroraStrings"))

if (module == "core" || module == "ai-chat") {
    compose.resources { packageOfResClass = "ru.aequicor.aurora.$identifier.resources" }
}
