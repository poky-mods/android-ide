package com.androidide.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.List;

/**
 * Persisted IDE, workspace and editor settings.
 */
public final class IdePreferences {

    public static final String DEFAULT_WORKSPACE =
            "/storage/emulated/0/Android-Ide-Projects/";

    private static final String PREFS_NAME = "android_ide_prefs";

    private static final String KEY_WORKSPACE_MODE = "workspace_mode";      // "disk" | "saf"
    private static final String KEY_CUSTOM_DISK_PATH = "custom_disk_path";
    private static final String KEY_SAF_TREE_URI = "saf_tree_uri";
    private static final String KEY_RECENT_PROJECTS = "recent_projects";
    private static final String KEY_THEME = "theme";                        // system | light | dark
    private static final String KEY_FONT_SIZE = "editor_font_size";
    private static final String KEY_FONT_FAMILY = "editor_font_family";
    private static final String KEY_LINE_NUMBERS = "editor_line_numbers";
    private static final String KEY_WORD_WRAP = "editor_word_wrap";
    private static final String KEY_AUTO_INDENT = "editor_auto_indent";
    private static final String KEY_SYNTAX_HIGHLIGHT = "editor_syntax_highlight";
    private static final String KEY_BRACKET_MATCH = "editor_bracket_match";
    private static final String KEY_STATUS_BAR = "editor_status_bar";
    private static final String KEY_CONFIRM_DELETE = "confirm_delete";
    private static final String KEY_TAB_SIZE = "editor_tab_size";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    private final SharedPreferences prefs;

    public IdePreferences(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void applyTheme() {
        switch (getTheme()) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }

    public String getTheme() {
        return prefs.getString(KEY_THEME, THEME_SYSTEM);
    }

    public void setTheme(String theme) {
        prefs.edit().putString(KEY_THEME, theme).apply();
        applyTheme();
    }

    public String getWorkspaceMode() {
        return prefs.getString(KEY_WORKSPACE_MODE, "disk");
    }

    public void setWorkspaceModeDisk() {
        prefs.edit().putString(KEY_WORKSPACE_MODE, "disk").apply();
    }

    public void setWorkspaceModeSaf(Uri treeUri) {
        prefs.edit()
                .putString(KEY_WORKSPACE_MODE, "saf")
                .putString(KEY_SAF_TREE_URI, treeUri.toString())
                .apply();
    }

    public String getCustomDiskPath() {
        String path = prefs.getString(KEY_CUSTOM_DISK_PATH, null);
        return path == null || path.isEmpty() ? DEFAULT_WORKSPACE : path;
    }

    public void setCustomDiskPath(String path) {
        prefs.edit().putString(KEY_CUSTOM_DISK_PATH, path).apply();
        setWorkspaceModeDisk();
    }

    public Uri getSafTreeUri() {
        String raw = prefs.getString(KEY_SAF_TREE_URI, null);
        return raw == null || raw.isEmpty() ? null : Uri.parse(raw);
    }

    public List<String> getRecentProjects() {
        String raw = prefs.getString(KEY_RECENT_PROJECTS, "");
        List<String> result = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            for (String item : raw.split("\n")) {
                if (!item.isEmpty()) {
                    result.add(item);
                }
            }
        }
        return result;
    }

    public void addRecentProject(String path) {
        List<String> items = new ArrayList<>(getRecentProjects());
        items.remove(path);
        items.add(0, path);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(items.size(), 12); i++) {
            if (i > 0) sb.append('\n');
            sb.append(items.get(i));
        }
        prefs.edit().putString(KEY_RECENT_PROJECTS, sb.toString()).apply();
    }

    public float getFontSize() {
        return prefs.getFloat(KEY_FONT_SIZE, 14f);
    }

    public void setFontSize(float size) {
        prefs.edit().putFloat(KEY_FONT_SIZE, size).apply();
    }

    public String getFontFamily() {
        return prefs.getString(KEY_FONT_FAMILY, "monospace");
    }

    public void setFontFamily(String family) {
        prefs.edit().putString(KEY_FONT_FAMILY, family).apply();
    }

    public boolean isLineNumbersEnabled() {
        return prefs.getBoolean(KEY_LINE_NUMBERS, true);
    }

    public void setLineNumbersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_LINE_NUMBERS, enabled).apply();
    }

    public boolean isWordWrapEnabled() {
        return prefs.getBoolean(KEY_WORD_WRAP, false);
    }

    public void setWordWrapEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WORD_WRAP, enabled).apply();
    }

    public boolean isAutoIndentEnabled() {
        return prefs.getBoolean(KEY_AUTO_INDENT, true);
    }

    public void setAutoIndentEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_INDENT, enabled).apply();
    }

    public boolean isSyntaxHighlightEnabled() {
        return prefs.getBoolean(KEY_SYNTAX_HIGHLIGHT, true);
    }

    public void setSyntaxHighlightEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SYNTAX_HIGHLIGHT, enabled).apply();
    }

    public boolean isBracketMatchEnabled() {
        return prefs.getBoolean(KEY_BRACKET_MATCH, true);
    }

    public void setBracketMatchEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BRACKET_MATCH, enabled).apply();
    }

    public boolean isStatusBarEnabled() {
        return prefs.getBoolean(KEY_STATUS_BAR, true);
    }

    public void setStatusBarEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_STATUS_BAR, enabled).apply();
    }

    public boolean isConfirmDeleteEnabled() {
        return prefs.getBoolean(KEY_CONFIRM_DELETE, true);
    }

    public void setConfirmDeleteEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_CONFIRM_DELETE, enabled).apply();
    }

    public int getTabSize() {
        return prefs.getInt(KEY_TAB_SIZE, 4);
    }

    public void setTabSize(int size) {
        prefs.edit().putInt(KEY_TAB_SIZE, size).apply();
    }
}
