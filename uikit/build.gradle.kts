plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
}

// Composite builds include only uikit/. Start the gallery from its parent checkout.
tasks.register<Exec>("runAurora") {
    group = "application"
    description = "Run Aurora Hot"
    workingDir(rootDir.parentFile)

    val python = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    commandLine(python, "scripts/coord.py", "gradle", "--project-cache-dir", ".gradle/aurora-hot",
        ":desktopApp:hotRun", "--no-auto")
}
