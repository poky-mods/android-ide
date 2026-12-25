package com.androidide.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.text.InputType;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;

import com.androidide.R;
import com.androidide.core.IdeApplication;
import com.androidide.core.IdePreferences;
import com.androidide.ui.preferences.TextSizePreference;
import com.androidide.ui.preferences.TextSizePreferenceDialogFragment;

/**
 * The single centralized Settings screen for the application.
 *
 * <p>Displays a hub of categorized preference screens backed by {@code res/xml/prefs_*.xml}. All
 * preference values are stored in {@link IdePreferences#PREF_NAME}, so XML edits and Java getters
 * stay synchronized, and existing installs keep their settings.</p>
 */
public final class PreferencesActivity extends BaseIdeActivity {

    public static final String EXTRA_CATEGORY = "prefs_category";
    public static final String CATEGORY_GENERAL = "general";
    public static final String CATEGORY_EDITOR = "editor";
    public static final String CATEGORY_LANGUAGES = "languages";
    public static final String CATEGORY_SDK = "sdk";
    public static final String CATEGORY_ABOUT = "about";

    private Toolbar toolbar;
    private View header;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preferences);
        toolbar = findViewById(R.id.prefs_toolbar);
        header = findViewById(R.id.prefs_header);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        if (savedInstanceState == null) {
            String category = getIntent().getStringExtra(EXTRA_CATEGORY);
            BasePreferenceFragment fragment = fragmentForCategory(category);
            if (fragment == null) {
                showHeader(true);
                setTitle(R.string.prefs_title);
                fragment = new RootPrefsFragment();
            } else {
                showHeader(false);
                setTitle(fragment.getScreenTitle());
            }
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.prefs_container, fragment)
                    .commit();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    void showHeader(boolean visible) {
        if (header != null) {
            header.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    void setScreenTitle(@StringRes int titleRes) {
        if (toolbar != null) {
            toolbar.setTitle(titleRes);
        }
    }

    @Nullable
    private static BasePreferenceFragment fragmentForCategory(@Nullable String category) {
        if (CATEGORY_GENERAL.equals(category)) {
            return new GeneralPrefsFragment();
        }
        if (CATEGORY_EDITOR.equals(category)) {
            return new EditorPrefsFragment();
        }
        if (CATEGORY_LANGUAGES.equals(category)) {
            return new JavaXmlPrefsFragment();
        }
        if (CATEGORY_SDK.equals(category)) {
            return new SdkPrefsFragment();
        }
        if (CATEGORY_ABOUT.equals(category)) {
            return new AboutPrefsFragment();
        }
        return null;
    }

    /** Common base for every preference sub-screen: shared store + live change notifications. */
    public abstract static class BasePreferenceFragment extends PreferenceFragmentCompat {

        private final SharedPreferences.OnSharedPreferenceChangeListener listener =
                (sharedPreferences, key) -> {
                    if (IdePreferences.KEY_THEME.equals(key)) {
                        IdeApplication.applyTheme();
                    }
                    IdeApplication.notifyPreferencesChanged();
                };

        protected abstract int getXmlRes();

        @StringRes
        protected abstract int getScreenTitle();

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            getPreferenceManager().setSharedPreferencesName(IdePreferences.PREF_NAME);
            setPreferencesFromResource(getXmlRes(), null);
            onPreferencesCreated();
        }

        protected void onPreferencesCreated() {
        }

        @Override
        public void onNavigateToScreen(PreferenceScreen screen) {
            super.onNavigateToScreen(screen);
            CharSequence title = screen.getTitle();
            if (title != null && getActivity() instanceof PreferencesActivity) {
                ((PreferencesActivity) getActivity()).showHeader(false);
                ((PreferencesActivity) getActivity()).toolbar.setTitle(title);
            }
        }

        @Override
        public void onDisplayPreferenceDialog(@NonNull Preference preference) {
            if (preference instanceof TextSizePreference) {
                String tag = TextSizePreferenceDialogFragment.getDialogTag();
                if (getParentFragmentManager().findFragmentByTag(tag) != null) {
                    return;
                }
                TextSizePreferenceDialogFragment fragment =
                        TextSizePreferenceDialogFragment.newInstance(preference.getKey());
                fragment.setTargetFragment(this, 0);
                fragment.show(getParentFragmentManager(), tag);
                return;
            }
            super.onDisplayPreferenceDialog(preference);
        }

        @Override
        public void onResume() {
            super.onResume();
            getPreferenceManager().getSharedPreferences()
                    .registerOnSharedPreferenceChangeListener(listener);
        }

        @Override
        public void onPause() {
            getPreferenceManager().getSharedPreferences()
                    .unregisterOnSharedPreferenceChangeListener(listener);
            super.onPause();
        }
    }

    /** Central Settings hub with shortcuts to every preference category. */
    public static final class RootPrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_root; }
        @Override protected int getScreenTitle() { return R.string.prefs_title; }

        @Override
        protected void onPreferencesCreated() {
            Preference sdkManager = findPreference("prefs_shortcut_sdk_manager");
            if (sdkManager != null) {
                sdkManager.setOnPreferenceClickListener(p -> {
                    startActivity(new Intent(requireContext(), SdkManagerActivity.class));
                    return true;
                });
            }
            Preference docs = findPreference("prefs_shortcut_docs");
            if (docs != null) {
                docs.setOnPreferenceClickListener(p -> openUrl(requireContext(), R.string.url_docs));
            }
        }
    }

    public static final class GeneralPrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_general; }
        @Override protected int getScreenTitle() { return R.string.prefs_category_general; }
    }

    public static final class EditorPrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_editor; }
        @Override protected int getScreenTitle() { return R.string.prefs_category_editor; }
    }

    public static final class NonPrintablePrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_nonprintable; }
        @Override protected int getScreenTitle() {
            return R.string.idepref_editor_paintingflags_title;
        }
    }

    public static final class JavaXmlPrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_java_xml; }
        @Override protected int getScreenTitle() { return R.string.prefs_category_languages; }

        @Override
        protected void onPreferencesCreated() {
            bindPositiveInt(this, "xml_max_line_width", 20, 400, 80);
            bindPositiveInt(this, "xml_preserved_new_lines", 0, 10, 2);
            bindPositiveInt(this, "xml_split_attributes_indent_size", 1, 16, 2);
        }
    }

    public static final class SdkPrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_sdk; }
        @Override protected int getScreenTitle() { return R.string.prefs_category_sdk; }

        @Override
        protected void onPreferencesCreated() {
            Preference manager = findPreference("prefs_sdk_open_manager");
            if (manager != null) {
                manager.setOnPreferenceClickListener(p -> {
                    startActivity(new Intent(requireContext(), SdkManagerActivity.class));
                    return true;
                });
            }
            EditTextPreference repo = findPreference(IdePreferences.KEY_SDK_REPO_BASE);
            if (repo != null) {
                repo.setOnPreferenceChangeListener((p, value) -> {
                    String base = String.valueOf(value).trim().replaceAll("/+$", "");
                    if (!base.startsWith("http://") && !base.startsWith("https://")) {
                        return false;
                    }
                    IdePreferences.setSdkRepoBase(base);
                    return true;
                });
            }
        }
    }

    public static final class AboutPrefsFragment extends BasePreferenceFragment {
        @Override protected int getXmlRes() { return R.xml.prefs_about; }
        @Override protected int getScreenTitle() { return R.string.prefs_category_about; }

        @Override
        protected void onPreferencesCreated() {
            Preference version = findPreference("prefs_about_version");
            if (version != null) {
                try {
                    PackageInfo info = requireContext().getPackageManager()
                            .getPackageInfo(requireContext().getPackageName(), 0);
                    version.setSummary(info.versionName + " (" + info.versionCode + ")");
                } catch (Exception ignored) {
                    version.setSummary("1.0.0");
                }
            }
            Preference docs = findPreference("prefs_about_docs");
            if (docs != null) {
                docs.setOnPreferenceClickListener(p -> openUrl(requireContext(), R.string.url_docs));
            }
            Preference source = findPreference("prefs_about_source");
            if (source != null) {
                source.setOnPreferenceClickListener(p -> openUrl(requireContext(), R.string.url_source));
            }
            Preference donate = findPreference("prefs_about_donate");
            if (donate != null) {
                donate.setOnPreferenceClickListener(p -> openUrl(requireContext(), R.string.url_donate));
            }
        }
    }

    private static void bindPositiveInt(PreferenceFragmentCompat fragment, String key,
                                        int min, int max, int fallback) {
        EditTextPreference preference = fragment.findPreference(key);
        if (preference == null) {
            return;
        }
        preference.setOnBindEditTextListener(
                editText -> editText.setInputType(InputType.TYPE_CLASS_NUMBER));
        preference.setOnPreferenceChangeListener((p, value) -> {
            try {
                int parsed = Integer.parseInt(String.valueOf(value).trim());
                return parsed >= min && parsed <= max;
            } catch (NumberFormatException ignored) {
                return false;
            }
        });
        preference.setDefaultValue(String.valueOf(fallback));
    }

    private static boolean openUrl(Context context, @StringRes int urlRes) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(urlRes))));
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
