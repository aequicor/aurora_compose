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
