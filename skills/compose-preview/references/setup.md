# Setup: install, update, and apply the plugin

The one install reference for the `compose-render` CLI and these skills.
People setting up for the first time: **start at <https://preview.coo.ee/start/>**.
Agents: only read this when `compose-preview` is actually missing; if a render
tool is attached, render first.

## Check first

```sh
compose-render --version && compose-render doctor
```

If that works you're done. Don't re-run an installer between previews: it is
idempotent for same-version runs but still does network probes. `doctor`
verifies Java 17+ on `PATH` (JDK 21/25 are fine; the renderer is compiled to
JDK 17 bytecode) and prints the exact command to fix `PATH` if needed.

## Project setup

The skill and its companion references live in `skills/compose-preview/`. Use a compatible existing renderer or MCP tool. If unavailable, report the missing tool and follow the project checks in `AGENTS.md`. Do not install or update skills in the user profile.

## MCP

The CLI bundles the local MCP server. Registering it with your agent host
(`compose-render mcp install`), troubleshooting it (`compose-render mcp
doctor` first, never re-install or kill the daemon to "refresh"), and the
**hosted** catalog server's single URL are all in [mcp.md](./mcp.md).

## Apply the Gradle plugin

The plugin is on Maven Central; most projects already have `mavenCentral()`
in their plugin repositories, so no credentials or extra registry config.
The full human-facing configuration reference is the
[compose-ai-tools site](https://preview.coo.ee/start/).

Apply the plugin in `<module>/build.gradle.kts` (replace the version with
the latest from
[compose-ai-tools releases](https://github.com/yschimke/compose-ai-tools/releases/latest)):

```kotlin
plugins {
    id("ee.schimke.composeai.preview") version "<latest>"
}

composePreview {
    variant.set("debug")   // Android build variant (default: "debug")
    sdkVersion.set(35)     // Robolectric SDK version (default: 35)
    enabled.set(true)      // set false to skip task registration
}
```

`sdkVersion` auto-detects from `android.compileSdk` when unset, but the render
range is narrower than the compile range: **SDK > 35 requires JDK 21+**. On a
project that compiles against a newer SDK (37 is current for the Android
samples) the build fails at configuration time with
`sdkVersion = N is outside the supported range`. Pin it explicitly, or run the
build on JDK 21+.

### Zero-Code Integration (Alternative)

You can apply the plugin dynamically without modifying the project's source code by using a Gradle init script. This is useful for agents operating in environments where they shouldn't or cannot modify the build files directly.

> **VS Code users:** the [`Compose Preview` extension](https://github.com/yschimke/compose-preview-vscode) already passes a bundled init script via `--init-script` on every Gradle invocation it makes, so its renders pick up Android / Compose projects with no extra setup. The instructions below are for CLI and CI flows that go through `./gradlew` directly.

Create a file named `~/.gradle/init.d/compose-ai-tools.gradle` with the following content:

```groovy
allprojects {
    buildscript {
        repositories {
            gradlePluginPortal()
            mavenCentral()
        }
        dependencies {
            classpath "ee.schimke.composeai.preview:ee.schimke.composeai.preview.gradle.plugin:latest.release"
        }
    }

    afterEvaluate { project ->
        if (System.getenv("COMPOSE_AI_TOOLS") == "true") {
            if (project.plugins.hasPlugin("com.android.application")) {
                if (!project.plugins.hasPlugin("ee.schimke.composeai.preview")) {
                    project.pluginManager.apply("ee.schimke.composeai.preview")
                    println "Applied ee.schimke.composeai.preview to ${project.name} via init script"
                }
            }
        }
    }
}
```

To enable it, set the environment variable:
```sh
export COMPOSE_AI_TOOLS=true
```

CMP Desktop projects additionally need
`implementation(compose.components.uiToolingPreview)` — the bundled `@Preview`
annotation has `SOURCE` retention and is invisible to classpath scanning
otherwise.

The Android variant relies on Robolectric with native graphics; the plugin
takes care of the relevant test/tooling dependencies. Agents MUST NOT run
internal tasks like `collectPreviewInfo` — they're wired by the plugin itself.
