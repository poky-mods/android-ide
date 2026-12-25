# AndroidIDE UI Styling Rebuild Plan

Goal: replace the ad-hoc dark-only styling with a cohesive, token-driven light/dark design that keeps
navigation, editor state, and form input intact across theme changes and configuration changes.

## Status: Phase 0 — Foundation (implemented)

- `UiTheme` is the single source of truth for light/dark/system resolution, `AppCompatDelegate`
  application, system-bar contrast, and in-process change notifications.
- `AndroidIdeTheme` derives its Material 3 `ColorScheme` from `UiTheme.isDark()` and subscribes to
  `UiTheme` change notifications so Compose recomposes in place.
- `values/colors.xml` (light default) + `values-night/colors.xml` (dark) + `values/themes.xml` /
  `values-night/themes.xml` give XML screens the same palette; `ic_launcher_background` stays dark
  so the launcher icon is never washed out in light mode.
- Every activity declares `android:configChanges="uiMode"` and `android:theme="@style/Theme.AndroidIDE"`;
  `PreferencesActivity` no longer calls `recreate()`. XML activities inherit `BaseIdeActivity` to
  refresh system bars and the Sora color scheme on `onConfigurationChanged`.
- Compose activities save screen/template/form state in `onSaveInstanceState` / `rememberSaveable`;
  `EditorActivity` no longer reopens default tabs on recreation.

## Phase 1 — Design tokens & typography

- Promote the duplicated palettes in `AndroidIdeTheme.kt`, `values/colors.xml`, and
  `values-night/colors.xml` to one shared token set: `ide.background`, `ide.surface`,
  `ide.surfaceAlt`, `ide.outline`, `ide.textPrimary`, `ide.textSecondary`, `ide.accent`,
  `ide.error`, `ide.warning`, `ide.success`. Compose reads them via `colorResource` so XML and
  Compose can never drift apart again.
- Define a single type scale (`IdeTypography`) with explicit `titleLarge`, `titleMedium`,
  `labelLarge`, `bodyMedium`, and monospace `bodySmall` for build logs and diagnostics.
- Standardize spacing (4/8/12/16/24/32 dp) and corner radii (12 dp cards, 14 dp buttons,
  20 dp hero surfaces); replace scattered hardcoded paddings in `MainScreen.kt` and XML layouts.

## Phase 2 — Composer home & onboarding reshaping

- Home action rows: convert the current icon-tinted `Card` rows into a two-column adaptive grid on
  tablets (`WindowSizeClass` / `BoxWithConstraints`) while keeping single-column list on phones.
  Replace the rotated chevron with a trailing `KeyboardArrowRight` and give each action a short
  subtitle from strings.
- Onboarding: add a top progress indicator with 4 labeled steps, replace dot glyphs with
  `LinearProgressIndicator` segments, and move the SDK setup status into a bordered `Card` with
  percentage and retry affordance. Keep `setupRunning`/`retryLabel` state in
  `onSaveInstanceState`.
- Template list: use `LazyVerticalGrid(Adaptive)` instead of `chunked(3)` rows so 2/3/4 columns
  adapt to width; give thumbnails a 16:10 aspect ratio with theme-aware placeholder and a
  language/SDK chip overlay.

## Phase 3 — Template details & project creation

- Group parameters into sections (Project / Module / Language & SDK) with `Card` containers and
  helper text; move validation next to each `OutlinedTextField` instead of a toast on failure.
- Keep the `mapSaver`-backed parameter map and extend it to cover numeric and list parameters as
  the template engine grows.
- Add a sticky bottom action bar with a progress state during `creatingProject` that survives
  in-place theme changes and rotation.

## Phase 4 — Editor chrome reshaping

- Toolbar: replace the single hamburger icon with a compact project name + branch/variant chip,
  keep Save/Search/Build in a consistent action order, and use theme-aware `?attr/` colors for
  `MaterialToolbar`, tab strip, status bar, and divider lines.
- File explorer drawer: add a header search field, indent guides, and file-type badges
  (`ic_file_java`, `ic_file_xml`, `ic_language_kotlin`) tinted with `@color/primaryIconColor`.
- Search/replace bar: turn the horizontal `EditText`/`Button` strip into a two-row responsive panel
  with match count, case/regex toggles, and icon buttons instead of text-only Find/Replace/×.
- Bottom sheet: add a drag handle / tab indicator underline driven by `@color/color_accent`, and
  color build-log lines by severity (`diagnostic_error`, `diagnostic_warning`, `diagnostic_success`).
- `SchemeAndroidIDE` already has light and dark palettes; wire `IdeCodeEditor.applyPreferences()`
  to `UiTheme.notifyChanged()` listeners so an in-place theme switch recolors open buffers without
  losing cursor position or undo history.

## Phase 5 — Settings, SDK manager, crash screen

- Settings: split into Editor / Appearance / SDK categories, add a live theme preview swatch, and
  apply font size / tab size / word wrap / line numbers / diagnostics immediately to the active
  editor via `codeEditor.applyPreferences()`.
- SDK manager: replace the plain `ListView` with a two-pane card list showing installed/download
  state, size, and a progress bar per platform; keep `configChanges="uiMode"` so an in-progress
  download is not interrupted by a theme switch.
- Crash screen: keep XML-only (per `AGENTS.md`), but adopt the shared tokens, a severity header,
  and a theme-aware monospace report card.

## Verification checklist

1. Light / Dark / System preference switches update every visible activity in place (no `recreate()`),
   with correct status/navigation bar icon contrast and editor syntax colors.
2. Rotation and theme switching preserve: onboarding slide + setup status, main screen + selected
   template + form values, open editor tabs + cursor position, and in-flight SDK downloads.
3. All `painterResource` IDs remain `<vector>` or PNG/JPG/WEBP (`AGENTS.md` Compose drawables rule).
4. CI (`gradle assembleDebug testDebugUnitTest`) passes; no local compiler is run in this sandbox.
