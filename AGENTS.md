# Project notes

## Current state (Phase 1)
- The existing application implementation under `app/` has been emptied (no sources, manifest, or module `build.gradle.kts`); only the root Gradle shell, README, LICENSE, and `.github` remain.
- Official AndroidIDE is cloned read-only at `reference/` (shallow clone, commit `77ee1a3`, 2024-10-18) for architectural study only; do not modify or build it as part of this project.
- Do not begin rebuilding the IDE until the user gives the next instructions.

## Reference architecture notes
- Multi-module Kotlin/Gradle app (`core/app`, `core/projects`, `core/lsp-*`, `editor/impl`, `java/lsp`, `java/javac-services`, `xml/lsp`, `tooling/*`, `termux/*`, `utilities/*`).
- Onboarding (`OnboardingActivity` + `IdeSetupConfigurationFragment` + `idesetup.sh`) installs Termux packages, full OpenJDK 17/21, Android SDK build-tools, platform-tools, and cmdline-tools from `androidide-tools/manifest.json`.
- `Environment.java` + `ToolsManager.java` extract bundled `libaapt2.so`, `android.jar`, color schemes, `init.gradle`, and `tooling-api-all.jar` into app files/home.
- Builds run through `GradleBuildService` -> `ToolingServerRunner` -> external JVM `tooling-api-all.jar` -> Gradle Tooling API (`ToolingApiServerImpl`), with `AndroidIDEGradlePlugin` / `AndroidIDEInitScriptPlugin` injected via init script.
- Editor UI: `EditorActivityKt` -> `EditorHandlerActivity` -> `ProjectHandlerActivity` -> `BaseEditorActivity`; `CodeEditorView` wraps `IDEEditor` (Sora `CodeEditor`) with TreeSitter languages, LSP client, completion/diagnostics/search; `EditorBottomSheet` hosts build output/log tabs; start drawer hosts `EditorSidebarFragment` (file tree, build variants, terminal).
- Java LSP (`java/lsp`, `java/javac-services`) uses reusable javac compiler/TreeSitter parser for completion, diagnostics, formatting, navigation, and code actions; XML LSP uses LemMinX DOM + Android resource tables.

## Build and verification
- IDE is a Java-first Android app (Gradle Kotlin DSL, AGP 8.7.3, Gradle 8.9, JDK 17, compileSdk 35, minSdk 26).
- Built externally by `.github/workflows/android-ci.yml` (`gradle assembleDebug testDebugUnitTest`); no Android SDK in the coding sandbox, so CI is the authoritative build check.
