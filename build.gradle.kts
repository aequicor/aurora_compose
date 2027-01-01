plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

tasks.register<Exec>("runAurora") {
    group = "application"
    description = "Run Aurora Hot"

    val python = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    // The coordinator owns the window and releases the build queue once hotRun starts.
    commandLine(python, "scripts/coord.py", "gradle", "--project-cache-dir", ".gradle/aurora-hot",
        ":desktopApp:hotRun", "--no-auto")
}
