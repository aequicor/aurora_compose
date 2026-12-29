This is a Kotlin Multiplatform project targeting Android, Web, Desktop (JVM).

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
  - Hot reload: `./gradlew :desktopApp:hotRun --auto`
  - Standard run: `./gradlew :desktopApp:run`
- Web app:
  - Wasm target (faster, modern browsers): `./gradlew :webApp:wasmJsBrowserDevelopmentRun`
  - JS target (slower, supports older browsers): `./gradlew :webApp:jsBrowserDevelopmentRun`

### GitHub Pages

The web app (Wasm target) is published to GitHub Pages automatically on every push to `master` or `main`
by the [deploy-web.yml](.github/workflows/deploy-web.yml) workflow.

To enable publishing for a repository, open **Settings → Pages** and set **Build and deployment → Source**
to **GitHub Actions**. After the workflow finishes, the site is available at
`https://<owner>.github.io/<repository>/`.

GitHub Pages can be very slow for large Wasm bundles, so the workflow also publishes the production
assets to a `web-dist` branch and serves them through the jsDelivr CDN using an immutable commit URL.
The generated `index.html` preloads the JS and both Wasm files in parallel and falls back to the
GitHub Pages copy of the assets if jsDelivr is unavailable. To prepare a local production build the
same way, run `node scripts/prepare-web-deploy.mjs webApp/build/dist/wasmJs/productionExecutable`.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/),
[Kotlin/Wasm](https://kotl.in/wasm/)…

We would appreciate your feedback on Compose/Web and Kotlin/Wasm in the public Slack channel [#compose-web](https://slack-chats.kotlinlang.org/c/compose-web).
If you face any issues, please report them on [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP).

## Aurora UI Kit

The sandbox lives in `shared/uikit`. One component or field variant owns one directory. Kotlin sources, docs and tests within it are separate source roots. `docs/Page.kt` is discovered by Gradle. The folder ID uses lower-case words separated by hyphens. The generated index lives under `shared/build/generated/aurora`.

- [Codex workflow](skills/catalog-component/SKILL.md) covers reference analysis, component creation, changes, transfer and visual checks.
- [Button example](shared/uikit/components/button/docs/Page.kt) links the live example to its specification. Define all animation behavior in [Motion](shared/uikit/motion/motion/commonMain), then reference a shared [profile](shared/uikit/motion/motion/docs/Profiles.kt) from the page. The same measurements appear in Motion and on the originating page.
- [Material text field](shared/uikit/components/material-text-field) and [outlined text area](shared/uikit/components/outlined-text-area) illustrate independent field variants. The [reader screen](shared/uikit/composer/reader-screen) accepts a browser slot and uses local sample content in the gallery.

### Verification

Use Python 3.9+ and the project Gradle wrapper. Run from the repository root.

```sh
python3 scripts/catalog.py list
./gradlew :shared:checkAuroraPages :shared:jvmTest :desktopApp:test
python3 -B scripts/test_catalog.py
./gradlew :androidApp:assembleDebug :webApp:jsBrowserDistribution :webApp:wasmJsBrowserDistribution
```

Run `AURORA_RECORD=1 ./gradlew :desktopApp:test --tests '*RecordingTest'` to refresh the PNG sheets and TSV samples in component folders. Review the changed frames and run the ordinary test suite again. The recorder renders Compose at 2 pixels per dp. The TSV header stores logical width, logical height, density, columns and optional keyframe indices. Time includes input dispatch. The player seeks to the nearest recorded timestamp and supports actual-pixel inspection. Keep each PNG sheet within 4096 × 4096 px.

### Theme interchange

Run `./gradlew :shared:jvmTest` to obtain the current Kotlin defaults. Run `python3 scripts/theme.py` to generate `build/aurora-theme/aurora.json`, `aurora.tokens.json` and standalone Kotlin sources. Rebuild a shared snapshot with `python3 scripts/theme.py --import-json build/aurora-theme/aurora.json --out build/imported-theme`. The import validates the Aurora schema and writes a separate theme without changing the running gallery.

The DTCG export uses px at unit scale and identifies the original dp and sp units in extensions. The standalone provider accepts the host's font and touch setting. Supply Golos Text for matching typography. Code examples use Compose UI, Foundation, Material 3 and animation. A transferred button needs its source plus MotionSample.kt, press/Press.kt, effects/hover-effect/commonMain/HoverEffect.kt and primitives/KeyboardFocus.kt alongside the theme.
