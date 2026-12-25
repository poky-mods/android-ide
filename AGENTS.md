# Project notes

## Current state (Phase 3 — Compose + exact AndroidIDE templates)
- `app/` is a Kotlin + Jetpack Compose Android IDE (AGP 8.7.3, compileSdk 35, minSdk 26, Kotlin 1.9.24, Compose compiler 1.5.14, Sora editor `0.23.4` from Maven Central). `reference/` remains a read-only clone (commit `77ee1a3`) for study only.
- Launcher icon is copied verbatim from `reference/core/resources/src/main/res/mipmap-*`.
- `com.androidide.ui.compose` + `MainActivity` / `OnboardingActivity` port AndroidIDE's 3-screen Compose flow (main actions -> Flexbox/grid template list -> recipe-driven template details).
- `app/src/main/assets/templates/**` (45 files) and `app/src/main/assets/common/gradle-wrapper.zip` are copied verbatim from the reference; `app/src/main/java/com/itsaky/androidide/templates/**` (76 Kotlin files) plus verbatim LemMinX XML-builder and AAPT config support classes port the exact AndroidIDE template engine (8 templates, Java and Kotlin output).
- Narrow compatibility shims under `com.android.SdkConstants`, `com.android.utils.ILogger`, `com.itsaky.androidide.{app,managers,utils,xml.permissions}` bridge reference-internal APIs; `jdkx.annotation.processing.*`, `jdkx.lang.model.*`, `jdkx.tools.*` and `com.squareup.javapoet.*` are ported verbatim from the reference's `composite-builds/build-deps` instead of using Maven JavaPoet (which requires JDK `javax.lang.model`).
- `com.androidide.compiler.BuildService` is an extension-point stub for a non-Gradle build pipeline. Gradle `.gradle`/`.gradle.kts` files in user projects are parsed as configuration inputs by `GradleConfigParser`.

## Crash / ANR handling
- `com.androidide.crash.CrashHandler` is installed first in `IdeApplication.onCreate`; it installs the `Thread.setDefaultUncaughtExceptionHandler` funnel and starts the vendored ANR-WatchDog (`app/src/main/java/com/github/anrwatchdog/*`, copied verbatim from NT Manager). ANR callbacks go through `CrashHandler.handleFatal`, so both crash kinds produce the same report (stack + device/app info + last 150 logcat lines) and open `com.androidide.crash.CrashActivity`.
- `CrashActivity` deliberately uses the XML layout `app/src/main/res/layout/activity_crash.xml` (viewBinding `ActivityCrashBinding`) and never Compose: it is the screen that must still render when Compose composition fails. Keep it XML.
- The app module has no ConstraintLayout and no MaterialButtons: the crash layout is a plain `LinearLayout` with `MaterialToolbar` and AppCompat `Button`s styled with `?android:attr/borderlessButtonStyle`.

## Architecture
- `com.androidide.core`: `IdeApplication`, `Environment`, `IdePreferences`, `SdkManager`, `ProjectInfo`.
- `com.androidide.project`: `GradleConfigParser`, `ProjectScanner`, `ProjectWorkspace`, `ProjectTemplateGenerator` (JVM fallback), `TemplateProjectCreator` (Compose/template-engine bridge).
- `com.androidide.compiler`: `BuildService`.
- `com.androidide.provider`: `IDEDocumentsProvider` ports the reference's SAF `DocumentsProvider` (`${applicationId}.documents`, guarded by `android.permission.MANAGE_DOCUMENTS`, `android.content.action.DOCUMENTS_PROVIDER`). It exposes `Environment.getHome()` (app files dir, including `projects/`) to external apps; document IDs are absolute file paths. `MainActivity.fromTreeUri` resolves tree URIs from `$packageName.documents` (docId = absolute path) and `com.android.externalstorage.documents` (`primary:<path>`).
- `com.androidide.editor`: `IdeCodeEditor` (Sora 0.23.4), Java/Xml languages, completion, diagnostics, `SchemeAndroidIDE`.
- `com.androidide.ui`: Compose `MainActivity`, `OnboardingActivity`, `EditorActivity`, `SdkManagerActivity`, `PreferencesActivity`.

## Themes
- `Theme.AndroidIDE` exists in `values/themes.xml` and `values-night/themes.xml`; both must declare an explicit `parent`. A dotted style name with no parent gets the implicit parent `Theme`, failing resource linking with `resource style/Theme not found`. Shared attributes live in `Theme.AndroidIDE.Base` so both configs inherit them.
- `UiTheme` is the single light/dark/system resolver; `values/colors.xml` is the light default and `values-night/colors.xml` the dark override. Every activity declares `android:configChanges="uiMode"` + `@style/Theme.AndroidIDE` to update in place without `recreate()`, XML activities extend `BaseIdeActivity`, and `AndroidIdeTheme` subscribes to `UiTheme` change notifications to recompose Compose in place. `UI_REBUILD_PLAN.md` tracks the widget/styling rebuild roadmap.

## Compose drawables
- Compose `painterResource` only accepts `<vector>` XML or PNG/JPG/WEBP: never pass `<layer-list>`, `<shape>`, `<animated-vector>`, `<adaptive-icon>` (including `R.mipmap.ic_launcher` on API 26+), or `<selector>` drawables. `R.drawable.ic_launcher_main` was converted from a layer-list to a single vector for this reason.

## Build and verification
- **Never invoke a local compiler/toolchain here** — compilation is done in GitHub CI (`.github/workflows/android-ci.yml`: `gradle assembleDebug testDebugUnitTest`) or on a PC.
- GitHub repo is `poky-mods/android-ide`; `/workspace/.git` is sync metadata, so use `gh -R poky-mods/android-ide` (e.g. `gh run list -R poky-mods/android-ide`, `gh run view <id> -R poky-mods/android-ide --log-failed`). Local files only reach CI after a commit/push.
- `app/build.gradle.kts` sets `lint.checkReleaseBuilds = false`: AGP's `lintVitalAnalyzeRelease` resolves an extra detached dependency graph from Maven Central and intermittently fails with HTTP 429 on CI; CI does not run lint.
- Do not add local shims for `org.jetbrains.annotations.*` (e.g. `NotNull`): they collide with the real `org.jetbrains:annotations` dependency at D8 dex merging; keep `org.jetbrains:annotations` as an explicit dependency instead.
- Stock Sora `0.23.4` API differs from the reference's `0.23.4-ce8de8e-SNAPSHOT`: `EditorColorScheme(boolean)`, `StyleReceiver`, `Spans` vs `Spans.Modifier`, 4-arg `DiagnosticDetail`, `TextRange.getStart()/getEnd()`, `ContentReference.getLineSeparator(int)`, 2-arg `EventReceiver` lambdas.
