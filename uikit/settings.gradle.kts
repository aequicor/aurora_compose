pluginManagement {
    resolutionStrategy {
        eachPlugin {
            // Also support hosts that resolve AGP directly in buildSrc.
            if (requested.id.id == "com.android.kotlin.multiplatform.library") {
                requested.version?.let { useModule("com.android.tools.build:gradle:$it") }
            }
        }
    }
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}

// A composite has its own catalog. A consumer can align its compiler, Android
// plugin and SDK levels in vendor/aurora.versions.properties without editing Git's pin.
rootProject.name = "aurora-uikit"
val galleryRoot = rootDir.parentFile
val versions = file("../../aurora.versions.properties")
val galleryBuild = gradle.parent?.startParameter?.let { parent ->
    (parent.projectDir ?: parent.currentDir).canonicalFile.toPath().startsWith(galleryRoot.toPath())
} == true
val overrides = java.util.Properties().apply {
    if (!galleryBuild && versions.isFile) versions.inputStream().use { load(it) }
}

// A host JVM can keep its JARs open while the gallery rebuilds with its own toolchain.
if (galleryBuild && versions.isFile) {
    gradle.beforeProject {
        layout.buildDirectory.set(galleryRoot.resolve("build/gallery-uikit/$name"))
    }
}
dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
            for (key in overrides.stringPropertyNames()) version(key, overrides.getProperty(key))
        }
    }
}

rootDir.listFiles().orEmpty().filter { it.resolve("module.properties").isFile }.sortedBy { it.name }.forEach {
    include(":${it.name}")
    project(":${it.name}").buildFileName = "../module.gradle.kts"
}
