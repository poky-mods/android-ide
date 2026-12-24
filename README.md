# Android-Ide

A **Java-first, non-Gradle mobile Android IDE** for creating and building Android applications directly on an Android device.

## Status: Phase 1 — Reference preparation

The previous prototype implementation under `app/` has been cleared. The official [AndroidIDE](https://github.com/AndroidIDEOfficial/AndroidIDE) repository has been cloned into `reference/` strictly as a read-only reference for studying architecture, UI, onboarding, editor, project management, and build-system design.

No rebuild of the IDE has started yet; await the next instructions.

## Upcoming vision (Phase 2+)
- Custom non-Gradle build pipeline: direct `aapt2`, Java compilation, DEX generation, APK packaging, signing, and installation.
- Java-first editor with syntax highlighting, completion, diagnostics, search/replace, file tabs, XML/resource editing, and UI features modeled on the reference IDE.
- Lightweight SDK setup: default `android.jar` for SDK 30, on-demand platform libraries, and an SDK manager.
- Static parsing of existing Gradle scripts as configuration input, without executing Gradle.

## License

MIT — see [LICENSE](LICENSE).
