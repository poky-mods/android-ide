# Project notes

## Current state (Phase 2 — UI & editor crossover)
- `app/` now contains a Java-only Android IDE rebuilt from scratch using the reference's UI/editor concepts; `reference/` remains a read-only clone (commit `77ee1a3`) for study only.
- No Gradle execution, no Gradle Tooling API, no Kotlin language support or Kotlin compiler dependencies. `com.androidide.compiler.BuildService` is an extension-point stub for the non-Gradle pipeline (aapt2 -> javac -> DEX -> APK -> sign -> install) to be implemented next. Its package was moved from `com.androidide.build` to `com.androidide.compiler` because a `build/` source path was excluded from the pushed repo.
- Gradle `.gradle`/`.gradle.kts` files in user projects are parsed as configuration inputs by `GradleConfigParser` and produce unsupported-feature warnings.

## Architecture
- `com.androidide.core`: `IdeApplication`, `Environment` (app-private projects/platforms/tools dirs), `IdePreferences`, `SdkManager` (SDK 30 android.jar at setup; on-demand platforms), `ProjectInfo`.
- `com.androidide.project`: `GradleConfigParser`, `ProjectScanner`, `ProjectWorkspace`, `ProjectTemplateGenerator`.
- `com.androidide.compiler`: `BuildService` (build pipeline extension point).
- `com.androidide.editor`: `IdeCodeEditor` (Sora 0.23.4), `JavaLanguage`/`JavaAnalyzeManager`, `XmlLanguage`/`XmlAnalyzeManager`, `SymbolIndex`, `AndroidResourceCompletion`, `SearchReplaceController`, `EditorTabManager`, `DiagnosticRegistry`, `SchemeAndroidIDE`.
- `com.androidide.ui`: `OnboardingActivity`, `MainActivity`, `EditorActivity`, `SdkManagerActivity`, `PreferencesActivity`, adapters, fragments.

## Build and verification
- Single-module Gradle Kotlin DSL, AGP 8.7.3, compileSdk 35, minSdk 26, Java 17, Sora editor `0.23.4` from Maven Central.
- **Never invoke a local compiler/toolchain here** — compilation is done in GitHub CI (`.github/workflows/android-ci.yml`: `gradle assembleDebug testDebugUnitTest`) or on a PC.
- GitHub repo is `poky-mods/android-ide`; `/workspace/.git` is a sync metadata dir, not a git checkout, so use `gh -R poky-mods/android-ide` (e.g. `gh run list -R poky-mods/android-ide`, `gh run view <id> -R poky-mods/android-ide --log-failed`). Local files only reach CI after a commit/push.
- `app/` uses stock Sora `0.23.4` from Maven Central, whose API differs from the reference's `0.23.4-ce8de8e-SNAPSHOT` fork: `EditorColorScheme(boolean)`, `StyleReceiver`, `Spans` vs `Spans.Modifier`, 4-arg `DiagnosticDetail`, `TextRange.getStart()/getEnd()`, `ContentReference.getLineSeparator(int)`, and 2-arg `EventReceiver` lambdas.
