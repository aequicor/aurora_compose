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

val kitTests = rootProject.file("shared/uikit").listFiles().orEmpty()
    .filter { it.isDirectory }
    .flatMap { it.listFiles().orEmpty().toList() }
    .map { it.resolve("desktopTest") }
kotlin.sourceSets.named("test") { kotlin.srcDirs(kitTests) }

tasks.withType<Test>().configureEach {
    val record = providers.environmentVariable("AURORA_RECORD").orNull == "1"
    inputs.property("recordMotion", record)
    outputs.upToDateWhen { !record }
    outputs.doNotCacheIf("motion recordings write development assets") { record }
}
