package com.androidide.ui.activities;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.CheckBoxPreference;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SeekBarPreference;

import com.androidide.R;
import com.androidide.core.IdeApplication;
import com.androidide.core.IdePreferences;

/** Application preferences using AndroidX Preference. */
public final class PreferencesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preferences);
        Toolbar toolbar = findViewById(R.id.prefs_toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.prefs_container, new PrefsFragment()).commit();
        }
    }

    public static final class PrefsFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.ide_preferences, rootKey);

            ListPreference theme = findPreference(IdePreferences.KEY_THEME);
            if (theme != null) {
                theme.setOnPreferenceChangeListener((pref, value) -> {
                    IdePreferences.setTheme(value.toString());
                    IdeApplication.applyTheme();
                    requireActivity().recreate();
                    return true;
                });
            }
            SeekBarPreference fontSize = findPreference(IdePreferences.KEY_FONT_SIZE);
            if (fontSize != null) {
                fontSize.setOnPreferenceChangeListener((pref, value) -> {
                    IdePreferences.setFontSize((Integer) value);
                    return true;
                });
            }
            SeekBarPreference tabSize = findPreference(IdePreferences.KEY_TAB_SIZE);
            if (tabSize != null) {
                tabSize.setOnPreferenceChangeListener((pref, value) -> {
                    IdePreferences.setTabSize((Integer) value);
                    return true;
                });
            }
            CheckBoxPreference wordWrap = findPreference(IdePreferences.KEY_WORD_WRAP);
            if (wordWrap != null) {
                wordWrap.setOnPreferenceChangeListener((pref, value) -> {
                    IdePreferences.setWordWrapEnabled((Boolean) value);
                    return true;
                });
            }
            CheckBoxPreference lineNumbers = findPreference(IdePreferences.KEY_LINE_NUMBERS);
            if (lineNumbers != null) {
                lineNumbers.setOnPreferenceChangeListener((pref, value) -> {
                    IdePreferences.setLineNumbersEnabled((Boolean) value);
                    return true;
                });
            }
            CheckBoxPreference diagnostics = findPreference(IdePreferences.KEY_SHOW_DIAGNOSTICS);
            if (diagnostics != null) {
                diagnostics.setOnPreferenceChangeListener((pref, value) -> {
                    IdePreferences.setDiagnosticsEnabled((Boolean) value);
                    return true;
                });
            }
        }
    }
}
