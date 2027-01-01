# Aurora UI Kit

A modular Compose Multiplatform library and a separate gallery for Android, Desktop JVM, Web JS and Web Wasm.

- [Подключение Aurora к KMP-приложению](integration/README.md) · [Стартовый промпт](integration/START.md) · [Скилл интеграции](skills/aurora-integration/SKILL.md)
- [Module map](integration/modules.tsv) · [Login fixture](integration/fixture) · [Agent chat and host API](shared/uikit/composer/agent-chat/docs/Specification.md)

The [standalone composite](uikit/settings.gradle.kts) supplies individual `ru.aequicor.aurora` dependencies. Applications pin the Git submodule and select the components they use. The gallery in `:shared` consumes these same modules alongside documentation, previews and examples. New code imports screen templates from `ru.aequicor.uikit.templates`. The original package remains available to existing `:shared` clients.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
  - Hot reload: `./gradlew :desktopApp:hotRun --auto`
  - Standard run: `./gradlew :desktopApp:run`
- Web app:
  - Wasm target (faster, modern browsers): `./gradlew :webApp:wasmJsBrowserDevelopmentRun`
  - JS target (slower, supports older browsers): `./gradlew :webApp:jsBrowserDevelopmentRun`

### Text rendering

Compose draws all visible text, including editable values, code and menus. On Desktop the theme
uses the platform's font hinting and fractional glyph positions. Web uses two variable fonts
derived from the bundled Inter and JetBrains Mono. Their `GRAD` axis adjusts stroke thickness
without moving carets or changing line breaks. The canvas matches the physical pixel grid at
fractional browser zoom.

The generated web fonts are checked in. If the source faces change, follow the instructions in
[`scripts/prepare-screen-fonts.py`](scripts/prepare-screen-fonts.py) to regenerate them.
The [font license](uikit/core/src/commonMain/composeResources/files/aurora-screen-ofl.txt) ships with the gallery.

### GitHub Pages

The [deploy-web.yml](.github/workflows/deploy-web.yml) workflow builds and tests the Wasm gallery on
pull requests. Pushes to `master` or `main` also publish it. You can redeploy from **Actions → Deploy
web app to GitHub Pages → Run workflow**. A failed build or browser check prevents deployment.

For the first deployment:

1. Open **Settings → Pages → Build and deployment → Source** and select **GitHub Actions**.
2. Push these changes to `master` or `main`, or run the workflow on the branch you want to publish.
3. Wait for the `deploy` job. Its environment link opens the site. This repository's address is
   [aequicor.github.io/aurora_compose](https://aequicor.github.io/aurora_compose/).

No custom secret or backend is required; the workflow uses `GITHUB_TOKEN`. The distribution includes
the gallery, fonts, icons, recordings and published agent skills. All local asset URLs are relative,
so it works at `https://<owner>.github.io/<repository>/`, at an account site's root, or on a custom
domain. Use a browser with Wasm GC support. The separate JS target remains available for local use.

Build and verify the same production files locally (JDK 21, Node.js 20+ and Python 3.9+):

```sh
./gradlew :shared:checkAuroraPages :webApp:wasmJsBrowserDistribution --console=plain
node --test scripts/prepare-web-deploy.test.mjs
node scripts/prepare-web-deploy.mjs webApp/build/dist/wasmJs/productionExecutable
npm ci --prefix scripts/web-tests
npm exec --prefix scripts/web-tests -- playwright install chromium
node scripts/web-tests/smoke.mjs webApp/build/dist/wasmJs/productionExecutable
python3 -m http.server 8080 --directory webApp/build/dist/wasmJs/productionExecutable
```

Open `http://localhost:8080/`. Serve the files over HTTP; opening `index.html` directly cannot load
Wasm resources. On Linux, use `playwright install --with-deps chromium` if browser system packages
are missing. The smoke test runs headless, serves the production files under `/aurora_compose/`,
and checks both Wasm files and their MIME types, Compose resources, language/theme changes, a
320 px viewport and reloading saved settings. Screenshots and `results.json` go to
`build/reports/web-smoke/`.

By default all assets are served directly by GitHub Pages. To enable the existing jsDelivr
acceleration, add the repository variable **Settings → Secrets and variables → Actions → Variables →
WEB_ASSETS_CDN** with value `true`. The workflow publishes assets to the `web-dist` branch and uses
an immutable commit URL after checking CDN availability. If that publication or availability check
fails, the deployment uses Pages assets. This option needs permission to push the `web-dist` branch.
The generated HTML also retries `webApp.js` locally if the CDN script fails to load; a later failure
of an individual CDN Wasm request requires a redeployment with the CDN variable disabled.

For a manual CDN build, append `--cdn-base https://cdn.example/path/` to the preparation command.
The smoke test then also checks CDN asset paths and a blocked-CDN script fallback using a local
mirror, without depending on the external CDN during browser tests.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/),
[Kotlin/Wasm](https://kotl.in/wasm/)…

We would appreciate your feedback on Compose/Web and Kotlin/Wasm in the public Slack channel [#compose-web](https://slack-chats.kotlinlang.org/c/compose-web).
If you face any issues, please report them on [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP).

## Aurora UI Kit

The sandbox lives in `shared/uikit`. One component or field variant owns one directory. Kotlin sources, docs and tests within it are separate source roots. `docs/Page.kt` is discovered by Gradle. Use a directory level per group and subgroup. Grouped package and directory names use underscores. Gradle turns the last segment into a hyphenated component ID, so navigation, recordings and saved links survive group moves. The generated index lives under `shared/build/generated/aurora`.

The gallery opens the newest entry in Components. `python3 scripts/catalog.py new components <id>` sets its UTC `addedAt` timestamp once. Preserve this value when updating an existing component. Select a sidebar heading to browse its grid, use the arrow to toggle the list, or select Home to browse all sections.

Group related pages by sharing a `GalleryGroup(section, id, title)` and passing it to `Page(group = …)`. Use `parent.child(id, title)` for another level. Each child inherits the section and searchable path. Keep IDs unique among siblings and reuse the same group instance for all its pages. The sidebar and grid derive their hierarchy from the generated pages.

For a nested page use `python3 scripts/catalog.py new components ai_chat/items/example_row`. It gets package `ru.aequicor.uikit.pages.ai_chat.items.example_row` and ID `example-row`. Set its shared `GalleryGroup` in the page. Use `Page.includes` for the actual parts of a composite component. The gallery renders these as links and checks for missing parts and cycles. `Page.related` points to other useful examples.

[AI-chat](shared/uikit/components/ai_chat) contains 13 reusable components and nine individual items. The [agent chat widget](shared/uikit/composer/agent-chat/docs/Specification.md) uses these components in the sandbox. Existing projects should update imports to `ru.aequicor.uikit.components.ai_chat` or `ru.aequicor.uikit.components.ai_chat.items`. The chat data model and `AuroraAgentChat` keep their package `ru.aequicor.uikit.chat`. Text fields follow `ru.aequicor.uikit.components.text_fields.<style>`.

For example, [Text fields](shared/src/commonMain/kotlin/ru/aequicor/uikit/gallery/FieldDocumentation.kt) groups single-line and multiline inputs by style. Outlined, Underlined and Plain share `FieldCore`. Material Classic uses a floating label. Configure the underline through `AuroraFocus.underlinedBorder`.

- [Codex workflow](skills/catalog-component/SKILL.md) covers reference analysis, component creation, changes, transfer and visual checks.
- [Button example](shared/uikit/components/button/docs/Page.kt) links the live example to its specification. Define all animation behavior in [Motion](shared/uikit/motion/motion/commonMain), then reference a shared [profile](shared/uikit/motion/motion/docs/Profiles.kt) from the page. The same measurements appear in Motion and on the originating page.
- [Material text field](shared/uikit/components/text_fields/material_classic/material_text_field) and [outlined text area](shared/uikit/components/text_fields/outlined/outlined_text_area) illustrate independent field variants. The [reader screen](shared/uikit/composer/reader-screen) accepts a browser slot and uses local sample content in the gallery.

### Localization

The gallery starts in Russian and remembers an explicit choice of Russian, English, Spanish, French, German or Portuguese. Catalog, icon and skill searches combine English with the selected language. You can mix words from both languages in one query. Identifiers stay searchable, and skill search also checks the original instruction text.

Search, including suggestions in `AuroraSearchTextField`, tries literal matches first, then physical keyboard layout corrections, then one typo per word of four or more characters. It accepts a missing, extra or substituted character and swapped neighbors. A query can mix layouts and typos without changing the input. For example, `ryjgrf` finds `Кнопка` in Russian, and `игещт` finds `Button`. Search recognizes Russian and US keyboard positions, as well as French AZERTY and German QWERTZ when those languages are selected.

Keep shared copy in [common strings](shared/src/commonMain/strings) and page-specific copy in `shared/uikit/<section>/<group path>/<component>/strings`. Each UTF-8 file holds one `Key=value` per line. Use `\n` for a line break. The catalog scaffold creates the six files for a new page. Gradle checks key uniqueness and translation coverage and generates `AuroraStrings` for every target.

Use the localized `<Prefix>Keywords` key for `Page.searchAliases`. Motion articles inherit the original page’s aliases. Pass the key itself to page metadata and read `AuroraStrings.Home.text` in Compose. Use `resolve(language)` outside Compose. Published skills supply their localized titles, summaries and `keywords-<language>` tags in the Markdown header so the original instructions can be copied verbatim.

Before completing a UI Kit or translation change, check every component and its previews in every language listed in `GalleryLanguage.entries`. Switch languages in place at 320 and 1280 dp in both themes. Labels must remain fully readable. Keep dimensions stable or animate changes through Motion so nearby controls do not jump. Follow the [language checks](skills/catalog-component/SKILL.md#проверка-всех-языков) and repeat them after fixing any issues.

### System defaults

Set interaction rules, spacing, shapes and motion once on `AuroraTheme`. Nested themes inherit these values. Individual controls can override their own defaults. See **Design System → Focus and selection** for current values and live examples.

```kotlin
AuroraTheme(themeMode, focus = AuroraFocus(ringWidth = 3.dp)) {
    Column {
        AuroraOutlinedTextField(name, onNameChange, "Name")
        AuroraButton("Save", onSave)
    }
}
```

Foundation `clickable` and `selectable` use the theme's keyboard indicator. Use `auroraClickable` or `auroraSelectable` for a custom shape. Build new editors with `AuroraTextInput` so Tab moves focus without changing field colors or inserting a tab.

### Project UI skills

**Design System → Agent skills** displays the repository instructions bundled by Gradle. For each new skill, keep its source in `skills/<id>/SKILL.md` and add the following fields to the existing YAML front matter. The opt-in flag publishes the full file in every kit build, including the web build. Keep private content out of published skills.

```yaml
metadata:
  aurora-ui: "true"
  aurora-order: "50"
  title-ru: "Название"
  title-en: "Title"
  description-ru: "Когда использовать скил."
  description-en: "When to use the skill."
```

Only the flag is required in metadata. The reader falls back to the directory ID and the skill's top-level `description`. Rebuild to refresh the list, descriptions and full text. The agent reads the same files when creating or importing components. See [the adaptation steps](skills/catalog-component/SKILL.md#адаптация-к-aurora).

### Verification

For shared UI changes follow the [Desktop approval workflow](AGENTS.md#согласование-desktop-версии). First build Desktop and run only the affected tests, e.g. `./gradlew :desktopApp:classes :desktopApp:test --tests 'ru.aequicor.AdaptiveButtonTest'` for the button. Check its previews in both themes and all languages at 320 and 1280 dp. Leave the relevant example open in the Desktop gallery, attach screenshots in chat and wait for explicit approval before running the full suites below or working on other targets. Any subsequent change to shared code requires a fresh Desktop review. For a task confined to one platform, check that platform directly.

For the complete external application check, start with a clean Git revision and follow the [two-mode integration suite](integration/README.md#повторяемая-проверка-на-отдельном-проекте). It checks the isolated login, graph, policy, browser input and recursive clones. The gallery suite below is independent.

Use Python 3.9+ and the project Gradle wrapper. Run from the repository root.

```sh
python3 scripts/catalog.py list
./gradlew :shared:checkAuroraPages :shared:checkAuroraLibraries :shared:jvmTest :desktopApp:test
python3 -B -m unittest discover -s scripts
./gradlew :androidApp:assembleDebug :webApp:jsBrowserDistribution :webApp:wasmJsBrowserDistribution
```

For a touch check, install the debug gallery on a dedicated portrait emulator with Russian selected. Set `ANDROID_SERIAL` to its serial number. Run `python3 scripts/android-tests/selection.py` to verify both hit targets, disabled states, partial selection and stable dimensions. For Chromium, run `node scripts/web-tests/selection.mjs` against the two production distributions. The [chat comparison guide](shared/uikit/composer/agent-chat/visualTest/README.md#сравнение-двух-сборок-чата) covers paired Desktop and browser captures.

Run `AURORA_RECORD=1 ./gradlew :desktopApp:test --tests '*RecordingTest'` to refresh the PNG sheets and TSV samples in component folders. Review the changed frames and run the ordinary test suite again. The recorder renders Compose at 2 pixels per dp. The TSV header stores logical width, logical height, density, columns and optional keyframe indices. Time includes input dispatch. The player seeks to the nearest recorded timestamp and supports actual-pixel inspection. Keep each PNG sheet within 4096 × 4096 px.

### Theme interchange

Run `./gradlew :shared:jvmTest` to obtain the current Kotlin defaults. Run `python3 scripts/theme.py` to generate `build/aurora-theme/aurora.json`, `aurora.tokens.json` and standalone Kotlin sources. Rebuild a shared snapshot with `python3 scripts/theme.py --import-json build/aurora-theme/aurora.json --out build/imported-theme`. The import validates the Aurora schema and writes a separate theme without changing the running gallery.

The DTCG export uses px at unit scale and identifies the original dp and sp units in extensions. The standalone provider accepts the host's font and touch setting. Supply Golos Text for matching typography. Code examples use Compose UI, Foundation, Material 3 and animation. A transferred button needs its source plus MotionSample.kt, press/Press.kt, effects/hover-effect/commonMain/HoverEffect.kt and primitives/KeyboardFocus.kt alongside the theme.
