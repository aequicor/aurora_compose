/**
 * Applied once from the host's root build.gradle.kts. Use the host Gradle
 * distribution's Kotlin parser in a separate JVM. No code from the app or
 * gallery, no extra plugin repository, and no compiler on the app classpath.
 */
require(project == rootProject) { "Apply Aurora checks at the root of the application" }
pluginManager.apply("base")

val host = layout.projectDirectory
val parser = fileTree(requireNotNull(gradle.gradleHomeDir).resolve("lib")) {
    include("kotlin-compiler-embeddable-*.jar", "kotlin-stdlib-*.jar",
        "kotlinx-coroutines-core-jvm-*.jar", "annotations-*.jar",
        "kotlin-script-runtime-*.jar", "kotlin-reflect-*.jar")
}
val compileUiRules = tasks.register<JavaCompile>("compileAuroraUiRules") {
    source(host.dir("vendor/aurora_compose/integration/checker"))
    classpath = parser
    destinationDirectory.set(layout.buildDirectory.dir("aurora/rules"))
    sourceCompatibility = "17"
    targetCompatibility = "17"
    options.release.set(17)
    options.encoding = "UTF-8"
    options.compilerArgs.add("-proc:none")
}

// Pass all registered source trees, even those that do not yet contain a Kotlin file.
// A sibling checkout under the repository is not a source set of the application.
val sourceRoots = allprojects.map { module ->
    module.layout.projectDirectory.dir("src").asFile.relativeTo(host.asFile).invariantSeparatorsPath
}.distinct().sorted()

fun registerUiCheck(name: String, action: String) = tasks.register<JavaExec>(name) {
    group = "verification"
    description = if (action == "capture") "Record pre-existing UI once" else "Check application sources against Aurora"
    dependsOn(compileUiRules)
    classpath(compileUiRules.flatMap { it.destinationDirectory }, parser)
    mainClass.set("AuroraUiCheck")
    maxHeapSize = "768m"
    systemProperty("java.awt.headless", "true")
    systemProperty("file.encoding", "UTF-8")
    args(host.asFile.absolutePath, action)
    args(sourceRoots)
    // Always rescan. A newly added file may contain a violation in an otherwise clean module.
}
val checkUiRules = registerUiCheck("checkAuroraUi", "verify")
registerUiCheck("captureAuroraUiBaseline", "capture")
allprojects {
    tasks.matching { it.name == "check" }.configureEach { dependsOn(checkUiRules) }
}
