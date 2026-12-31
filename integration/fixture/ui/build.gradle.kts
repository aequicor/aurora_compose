import org.gradle.api.artifacts.component.ComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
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
    js { browser(); binaries.executable() }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser(); binaries.executable() }
    android {
        namespace = "example.login.ui"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 24
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
        }
        jvmMain.dependencies { implementation(compose.desktop.currentOs) }
        commonTest.dependencies { implementation(libs.kotlin.test) }
        jvmTest.dependencies { implementation(libs.compose.uiTest) }
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("java.awt.headless", "true")
    outputs.dir(layout.buildDirectory.dir("login"))
}

// Traverse resolved variants, including transitive dependencies of the composite.
val resolvedAurora = configurations.named("jvmCompileClasspath")
    .flatMap { it.incoming.resolutionResult.rootComponent }
    .map { root ->
        val pending = ArrayDeque<ResolvedComponentResult>()
        val seen = mutableSetOf<ComponentIdentifier>()
        val selected = mutableSetOf<String>()
        pending.add(root)
        while (pending.isNotEmpty()) {
            val item = pending.removeFirst()
            if (!seen.add(item.id)) continue
            val version = item.moduleVersion
            if (version?.group == "ru.aequicor.aurora") selected.add(version.name)
            val id = item.id
            if (id is ProjectComponentIdentifier && id.projectName in setOf("shared", "gallery", "desktopApp", "webApp")) {
                error("Gallery dependency leaked into the application: $id")
            }
            item.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { pending.add(it.selected) }
        }
        selected.sorted().joinToString(",")
    }

val expectedAurora = providers.gradleProperty("aurora.expected").orElse("")
tasks.register("verifyAuroraGraph") {
    group = "verification"
    inputs.property("actual", resolvedAurora)
    inputs.property("expected", expectedAurora)
    doLast {
        val actual = inputs.properties.getValue("actual")
        val expected = inputs.properties.getValue("expected")
        println("AURORA_GRAPH=$actual")
        check(actual == expected) { "Expected exactly [$expected], resolved [$actual]" }
    }
}
