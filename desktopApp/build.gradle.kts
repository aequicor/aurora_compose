import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)

    testImplementation(libs.jna)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.compose.uiTest)
    testImplementation(compose.desktop.currentOs)
}

compose.desktop {
    application {
        mainClass = "ru.aequicor.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "ru.aequicor"
            packageVersion = "1.0.0"
        }
    }
}

val kitPages = rootProject.fileTree("shared/uikit") { include("**/docs/Page.kt") }
val kitTests = kitPages.files.map { it.parentFile.parentFile.resolve("desktopTest") }
kotlin.sourceSets.named("test") { kotlin.srcDirs(kitTests) }

tasks.withType<Test>().configureEach {
    inputs.files(rootProject.fileTree("shared/uikit") { include("**/docs/Specification.md") })
        .withPathSensitivity(PathSensitivity.RELATIVE)
    val record = providers.environmentVariable("AURORA_RECORD").orNull == "1"
    inputs.property("recordMotion", record)
    outputs.upToDateWhen { !record }
    outputs.doNotCacheIf("motion recordings write development assets") { record }
}

// Hot Reload 1.3 snapshots only projects in the current build. Track the
// included UI kit's JVM jars too, without changing the packaged classpath.
@OptIn(org.jetbrains.compose.reload.InternalHotReloadApi::class)
fun Project.trackAuroraHotReload() {
    val kitJars = configurations.runtimeClasspath.get().incoming.artifactView {
        componentFilter { id ->
            id is org.gradle.api.artifacts.component.ProjectComponentIdentifier &&
                id.build.buildPath == ":aurora-uikit"
        }
    }.files
    tasks.withType<org.jetbrains.compose.reload.gradle.ComposeHotSnapshotTask>().configureEach {
        if (name == "hotSnapshotMain") classpath.from(kitJars)
    }
}
trackAuroraHotReload()
