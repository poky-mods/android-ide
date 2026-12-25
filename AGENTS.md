# Project notes

## Current state (Phase 4 — XML-only UI + exact AndroidIDE templates)
- `app/` is a Kotlin + Java XML-view Android IDE (AGP 8.7.3, compileSdk 35, minSdk 26, Kotlin 1.9.24, Sora editor `0.23.4` from Maven Central). No Jetpack Compose dependency or `com.androidide.ui.compose` sources remain; `UI_REBUILD_PLAN.md` tracks the XML rebuild roadmap. `reference/` remains a read-only clone (commit `77ee1a3`) for study only.
- Launcher icon is copied verbatim from `reference/core/resources/src/main/res/mipmap-*`.
- `MainActivity` and `OnboardingActivity` are XML + ViewBinding (`BaseIdeActivity`, `ActivityMainBinding`, `ActivityOnboardingBinding`); `com.androidide.ui.adapters` hosts their RecyclerView/ViewPager2 adapters. The 3-screen main flow (home actions -> template grid -> dynamic parameter form) is XML; `OnboardingActivity` is the LAUNCHER but skips straight to `MainActivity` when `IdePreferences.isSetupComplete()` or SDK platform 30 is installed; setup completion is persisted as soon as the SDK download succeeds (not only on the Finish slide). Bind `<include>` layouts via their own root IDs (`ScreenMainHomeBinding.bind(binding.root.findViewById(R.id.screen_home))`), never via `binding.root`: generated `bind()` casts the view to the included layout's root type and throws `ClassCastException` at runtime.
- `app/src/main/assets/templates/**` (45 files) and `app/src/main/assets/common/gradle-wrapper.zip` are copied verbatim from the reference; `app/src/main/java/com/itsaky/androidide/templates/**` (76 Kotlin files) plus verbatim LemMinX XML-builder and AAPT config support classes port the exact AndroidIDE template engine (8 templates, Java and Kotlin output). Template sources may contain Compose *generated code* strings; that is intentional and unrelated to the host app's UI.
- Narrow compatibility shims under `com.android.SdkConstants`, `com.android.utils.ILogger`, `com.itsaky.androidide.{app,managers,utils,xml.permissions}` bridge reference-internal APIs; `jdkx.annotation.processing.*`, `jdkx.lang.model.*`, `jdkx.tools.*` and `com.squareup.javapoet.*` are ported verbatim from the reference's `composite-builds/build-deps` instead of using Maven JavaPoet (which requires JDK `javax.lang.model`).
- `com.androidide.compiler.BuildService` is an extension-point stub for a non-Gradle build pipeline. Gradle `.gradle`/`.gradle.kts` files in user projects are parsed as configuration inputs by `GradleConfigParser`.

## Crash / ANR handling
- `com.androidide.crash.CrashHandler` is installed first in `IdeApplication.onCreate`; it installs the `Thread.setDefaultUncaughtExceptionHandler` funnel and starts the vendored ANR-WatchDog (`app/src/main/java/com/github/anrwatchdog/*`, copied verbatim from NT Manager). ANR callbacks go through `CrashHandler.handleFatal`, so both crash kinds produce the same report (stack + device/app info + last 200 logcat lines, configurable via `CrashHandler.LOGCAT_LINES`) and open `com.androidide.crash.CrashActivity`.
- `CrashActivity` deliberately uses the XML layout `app/src/main/res/layout/activity_crash.xml` (viewBinding `ActivityCrashBinding`) and no custom views: it is the screen that must still render when the crashed screen's UI fails. Keep it XML.
- The crash layout is a plain `LinearLayout` with `MaterialToolbar` and AppCompat `Button`s styled with `?android:attr/borderlessButtonStyle`.

## Dialogs
- All `AlertDialog.Builder` instantiations have been replaced with `MaterialAlertDialogBuilder` for Material Design dialogs in `MainActivity.kt`, `EditorActivity.java`, `SdkManagerActivity.java`, and `TextSizePreference.java`.

## Architecture
- `com.androidide.core`: `IdeApplication`, `Environment`, `IdePreferences`, `SdkManager`, `ProjectInfo`, `UiTheme`.
- `com.androidide.project`: `GradleConfigParser`, `ProjectScanner`, `ProjectWorkspace`, `ProjectTemplateGenerator` (JVM fallback), `TemplateProjectCreator` (XML/template-engine bridge).
- `com.androidide.compiler`: `BuildService`.
- `com.androidide.provider`: `IDEDocumentsProvider` ports the reference's SAF `DocumentsProvider` (`${applicationId}.documents`, guarded by `android.permission.MANAGE_DOCUMENTS`, `android.content.action.DOCUMENTS_PROVIDER`). It exposes `Environment.getHome()` (app files dir, including `projects/`) to external apps; document IDs are absolute file paths. `MainActivity.fromTreeUri` resolves tree URIs from `$packageName.documents` (docId = absolute path) and `com.android.externalstorage.documents` (`primary:<path>`).
- `com.androidide.editor`: `IdeCodeEditor` (Sora 0.23.4), Java/Xml languages, completion, diagnostics, `SchemeAndroidIDE`.
- `com.androidide.ui`: XML `MainActivity`, `OnboardingActivity`, `EditorActivity`, `SdkManagerActivity`, `PreferencesActivity`, plus `BaseIdeActivity`, `com.androidide.ui.adapters`, `com.androidide.ui.fragments`.

## Themes & XML styling
- Every dotted style name in `values/themes.xml` and `values/styles.xml` must declare an explicit `parent`: AAPT2 otherwise infers the prefix before the last dot as the parent (e.g. `Widget.Ide.Divider` -> `style/Widget.Ide`, `Theme.AndroidIDE` -> `style/Theme`), failing resource linking with `resource style/... not found`. Shared attributes live in `Theme.AndroidIDE.Base` (parent `Theme.MaterialComponents.DayNight.NoActionBar`, required by Material widgets such as `TextInputLayout`, `SwitchMaterial`, `MaterialAutoCompleteTextView`) so both configs inherit them.
- `values/colors.xml` is the light default and `values-night/colors.xml` the dark override; `values/styles.xml` and `values/dimens.xml` hold shared widget/text styles and spacing. `UiTheme` is the single light/dark/system resolver. Every activity declares `android:configChanges="uiMode"` + `@style/Theme.AndroidIDE` to update in place without `recreate()`, and XML activities extend `BaseIdeActivity` to refresh system bars and the Sora scheme on `onConfigurationChanged`.

## Sora editor pitfalls
- `TextStyle.makeStyle(foregroundColorId, backgroundColorId, bold, italic, strikeThrough)`: the second argument is a **background** color id, not a foreground fallback. Always pass `0` for no background — passing `EditorColorScheme.TEXT_NORMAL` paints a near-black rectangle behind every syntax span in light mode.
- Stock Sora `0.23.4` API differs from the reference's `0.23.4-ce8de8e-SNAPSHOT`: `EditorColorScheme(boolean)`, `StyleReceiver`, `Spans` vs `Spans.Modifier`, 4-arg `DiagnosticDetail`, `TextRange.getStart()/getEnd()`, `ContentReference.getLineSeparator(int)`, 2-arg `EventReceiver` lambdas.

## Build and verification
- **Never invoke a local compiler/toolchain here** — compilation is done in GitHub CI (`.github/workflows/android-ci.yml`: `gradle assembleDebug testDebugUnitTest`) or on a PC.
- GitHub repo is `poky-mods/android-ide`; `/workspace/.git` is sync metadata, so use `gh -R poky-mods/android-ide` (e.g. `gh run list -R poky-mods/android-ide`, `gh run view <id> -R poky-mods/android-ide --log-failed`). Local files only reach CI after a commit/push.
- `app/build.gradle.kts` sets `lint.checkReleaseBuilds = false`: AGP's `lintVitalAnalyzeRelease` resolves an extra detached dependency graph from Maven Central and intermittently fails with HTTP 429 on CI; CI does not run lint.
- Do not add local shims for `org.jetbrains.annotations.*` (e.g. `NotNull`): they collide with the real `org.jetbrains:annotations` dependency at D8 dex merging; keep `org.jetbrains:annotations` as an explicit dependency instead.
