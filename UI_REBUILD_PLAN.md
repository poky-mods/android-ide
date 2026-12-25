# AndroidIDE XML UI Rebuild Plan

Goal: a cohesive, token-driven **XML + Java/Kotlin** UI (AppCompat, Material Components,
RecyclerView, ViewPager2, ViewBinding) with no Jetpack Compose in the app module. Keep
navigation, editor state, and form input intact across theme and configuration changes,
and keep the exact AndroidIDE template engine and Sora editor untouched.

Decision: drop Compose-based screens. Compose added a second theming system, a separate
drawable/resource rule set, and an extra crash surface while only `MainActivity` and
`OnboardingActivity` used it. Everything else is already XML. Rebuilding the remaining two
flows in XML gives one palette, one view system, and one state-restoration mechanism.

## Status: Phases 0–5 implemented (reference-aligned editor & centralized settings)

### Phase 4 — Editor chrome reshaping (implemented)
- `activity_editor.xml` mirrors the reference shell: dimmed `DrawerLayout` (`@color/surface_dim`), 28dp rounded `MaterialCardView` content card including `content_editor.xml`, and a `NavigationView` start drawer including `layout_editor_sidebar.xml` (bind included roots by their own IDs).
- `content_editor.xml`: `AppBarLayout` with icon-only `MaterialToolbar` (`menu_editor.xml`), `LinearProgressIndicator`, and scrollable `TabLayout` file tabs (`item_editor_tab.xml`); two-row icon search/replace bar (case + regex toggles); `IdeCodeEditor`; status bar; and `layout_editor_bottom_sheet.xml` with `BottomSheetBehavior` (40dp peek, 56dp status/swipe-hint header, clear/share FABs, icon `TabLayout` in `BottomSheetFragment`).
- `layout_editor_sidebar.xml`: 56dp `NavigationRailView` (launcher header + `menu_editor_sidebar.xml`: File tree, Build variants, Terminal, Preferences, Close project), title, and `EditorSidebarFragment` with file filter, build variant chooser, and a working shell terminal.
- `IdeCodeEditor.applyPreferences()` wires all reference editor options (font size, tab size, color scheme, 5 non-printable flags, ligatures, custom font, soft tabs, word wrap, magnifier, ICU, auto-save, visible password, backspace behavior, sticky scroll, pin line numbers, highlight current line, cursor animation, diagnostics); `IdeXmlFormatter` honors all 15 XML formatting preferences via the ported LemMinX `XmlBuilder`.

### Phase 5 — Settings, SDK manager, crash screen (implemented)
- `PreferencesActivity` is the single Settings hub (`prefs_root.xml` -> `prefs_general.xml`, `prefs_editor.xml`, `prefs_nonprintable.xml`, `prefs_java_xml.xml`, `prefs_sdk.xml`, `prefs_about.xml`), with `EXTRA_CATEGORY` deep-links, a Material `Slider` font-size dialog (`layout_text_size_slider.xml`, `TextSizePreference`), and `preferenceManager.sharedPreferencesName = "androidide_prefs"` so every XML preference and `IdePreferences` getter share one store and existing installs migrate cleanly.
- All settings entry points (main home action, main overflow, editor overflow, editor drawer rail) open `PreferencesActivity`; `SdkManagerActivity` remains the distinct platform installer. Home Terminal opens a working shell dialog, Donate/Docs open real URLs, and no shortcut is decorative.

### Phase 0 — Compose removal & editor rendering fix (implemented)

- `app/build.gradle.kts`: Compose compiler options, `buildFeatures.compose`, Compose BOM,
  `activity-compose`, `lifecycle-*-compose`, and `ui-tooling` removed. Kotlin plugin stays
  for the ported template engine and Kotlin activities; `viewBinding = true` stays.
- `com.androidide.ui.compose` deleted. `MainActivity` and `OnboardingActivity` now extend
  `BaseIdeActivity` and inflate XML layouts; `UiTheme` is the single light/dark/system
  resolver for all XML activities and the Sora color scheme.
- `TokenAnalyzer.style()` passes background color id `0` (transparent) to
  `TextStyle.makeStyle` instead of `EditorColorScheme.TEXT_NORMAL`. Passing `TEXT_NORMAL`
  painted a near-black rectangle behind every syntax span in light mode.
- `values/colors.xml` (light default) + `values-night/colors.xml` (dark) +
  `values/themes.xml` / `values-night/themes.xml` supply the shared palette; shared
  attributes live in `Theme.AndroidIDE.Base` so both night configurations inherit them.
- Every activity declares `android:configChanges="uiMode"` and
  `android:theme="@style/Theme.AndroidIDE"`; XML activities extend `BaseIdeActivity` to
  refresh system bars and the Sora scheme on `onConfigurationChanged` without `recreate()`.

## Phase 1 — Shared XML design tokens, typography & widget styles (implemented)

- Keep one palette in `values/colors.xml` / `values-night/colors.xml` with semantic names:
  `background`, `surface`, `surface_alt`, `divider`, `text_primary`, `text_secondary`,
  `color_primary`, `color_accent`, `diagnostic_error`, `diagnostic_warning`,
  `diagnostic_success`. No activity or adapter hardcodes hex colors.
- Add `values/styles.xml` (and `values/dimens.xml`) defining `Widget.Ide.Button`,
  `Widget.Ide.OutlinedButton`, `Widget.Ide.Card`, `Widget.Ide.TextInput`,
  `Widget.Ide.Toolbar`, `Widget.Ide.Tab`, and `Widget.Ide.ProgressBar` with consistent
  4/8/12/16/24/32 dp spacing, 12 dp cards, and 14 dp buttons.
- Define the text scale in `styles.xml` (`TextAppearance.Ide.TitleLarge`,
  `TitleMedium`, `BodyMedium`, `LabelLarge`, `MonoBodySmall` for build logs and
  diagnostics) and apply it in layouts instead of scattered `textSize` attributes.
- `Theme.AndroidIDE.Base` wires `colorPrimary`, `colorAccent`, `android:windowBackground`,
  `android:textColorPrimary`, `android:textColorSecondary`, and `?attr/` references for
  toolbars, tab strips, and dividers so night mode flips every screen in place.

## Phase 2 — Onboarding (XML, implemented)

- `activity_onboarding.xml`: `ViewPager2` for 4 slides, labeled step progress segments,
  and a full-width Continue/Retry/Finish button.
- `fragment_onboarding_slide.xml`: launcher hero on slide 0, title/body from strings,
  and a bordered SDK setup status card with percentage + `ProgressBar` on slide 2.
- `OnboardingSlideAdapter` binds slides from resources and exposes a refresh hook so
  SDK download progress updates the visible slide without recreating the pager.
- Preserve `shouldSkipOnboarding()` (setup complete or default platform installed),
  POST_NOTIFICATIONS request on slide 1, retry state, and
  `onSaveInstanceState`/`onRestoreInstanceState` for page + setup status.

## Phase 3 — Main screen & project creation wizard (XML, implemented)

- `activity_main.xml`: `MaterialToolbar` + 3 screen containers (home, template list,
  template details) switched with opacity/translation animations (GPU-composited only).
- Home screen: hero header + `RecyclerView` of reference AndroidIDE actions
  (Create project, Open existing project, Clone from Git, Terminal, Preferences, Donate,
  Docs) as icon + label + trailing chevron rows, plus recent projects.
- Template list: `RecyclerView` with `GridLayoutManager` whose span count adapts to
  available width (2 on phones, 3–4 on tablets); `item_template_card.xml` shows the
  reference thumbnail and template name.
- Template details: dynamic `RecyclerView` form built from `Template.parameters`
  (`StringParameter` -> `TextInputLayout`/`EditText`, `BooleanParameter` -> `SwitchMaterial`,
  `EnumParameter` -> `MaterialAutoCompleteTextView` / `Spinner`), inline validation
  errors from `TemplateProjectCreator.validate`, and a sticky Previous/Create action bar
  with a progress indicator.
- Save screen index, selected template id, `creatingProject`, and all form values in
  `onSaveInstanceState`; `onBackPressedDispatcher` handles screen back navigation.

## Phase 4 — Editor chrome reshaping

- Toolbar: project name + variant/status chip, consistent Save / Find / Build action order,
  and theme-aware `?attr/` colors for `MaterialToolbar`, tab strip, status bar, dividers.
- File explorer drawer: header search field, indent guides, and file-type badges
  (`ic_file_java`, `ic_file_xml`, `ic_language_kotlin`) tinted with `@color/color_accent`.
- Search/replace bar: two-row responsive panel with match count, case/regex toggles, and
  icon buttons instead of a cramped horizontal text-button strip.
- Bottom sheet: tab indicator underline driven by `@color/color_accent`, severity-colored
  build-log lines (`diagnostic_error`, `diagnostic_warning`, `diagnostic_success`).
- `SchemeAndroidIDE` has light and dark palettes; `BaseIdeActivity.onUiModeChanged` calls
  `IdeCodeEditor.applyPreferences()` so an in-place theme switch recolors open buffers
  without losing cursor position or undo history.

## Phase 5 — Settings, SDK manager, crash screen

- Settings: split into Editor / Appearance / SDK categories, apply font size / tab size /
  word wrap / line numbers / diagnostics immediately to the active editor via
  `codeEditor.applyPreferences()`.
- SDK manager: card list showing installed/download state, size, and per-platform progress;
  keep `configChanges="uiMode"` so a theme switch does not interrupt downloads.
- Crash screen: XML-only (per `AGENTS.md`), shared tokens, severity header, theme-aware
  monospace report card.

## Verification checklist

1. Light / Dark / System preference switches update every visible activity in place
   (no `recreate()`), with correct status/navigation bar icon contrast and editor syntax
   colors — no black span backgrounds in light mode.
2. Rotation and theme switching preserve: onboarding slide + setup status, main screen +
   selected template + form values, open editor tabs + cursor position, and in-flight SDK
   downloads.
3. No `androidx.compose` dependency, no `com.androidide.ui.compose` sources, and no
   `setContent` calls remain in `app/`.
4. CI (`gradle assembleDebug testDebugUnitTest`) passes; no local compiler is run in this
   sandbox (see `AGENTS.md`).
