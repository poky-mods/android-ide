package com.androidide.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Persistent IDE preferences and recent project list. */
public final class IdePreferences {

    private static final String PREF_NAME = "androidide_prefs";

    public static final String KEY_SETUP_COMPLETE = "setup_complete";
    public static final String KEY_THEME = "theme"; // light, dark, system
    public static final String KEY_FONT_SIZE = "font_size";
    public static final String KEY_TAB_SIZE = "tab_size";
    public static final String KEY_WORD_WRAP = "word_wrap";
    public static final String KEY_LINE_NUMBERS = "line_numbers";
    public static final String KEY_SHOW_DIAGNOSTICS = "show_diagnostics";
    public static final String KEY_RECENT_PROJECTS = "recent_projects";
    public static final String KEY_DEFAULT_SDK = "default_sdk";
    public static final String KEY_BUILD_TOOLS_VERSION = "build_tools_version";
    public static final String KEY_SDK_REPO_BASE = "sdk_repo_base";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    public static final int DEFAULT_SDK = 30;
    public static final String DEFAULT_BUILD_TOOLS = "30.0.3";
    public static final String DEFAULT_SDK_REPO_BASE =
            "https://dl.google.com/android/repository";

    private static SharedPreferences prefs;

    private IdePreferences() {
    }

    public static void init(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static SharedPreferences prefs() {
        if (prefs == null) {
            throw new IllegalStateException("IdePreferences.init(Context) has not been called");
        }
        return prefs;
    }

    public static boolean isSetupComplete() {
        return prefs().getBoolean(KEY_SETUP_COMPLETE, false);
    }

    public static void setSetupComplete(boolean complete) {
        prefs().edit().putBoolean(KEY_SETUP_COMPLETE, complete).apply();
    }

    public static String getTheme() {
        return prefs().getString(KEY_THEME, THEME_SYSTEM);
    }

    public static void setTheme(String theme) {
        prefs().edit().putString(KEY_THEME, theme).apply();
    }

    public static int getFontSize() {
        return prefs().getInt(KEY_FONT_SIZE, 14);
    }

    public static void setFontSize(int size) {
        prefs().edit().putInt(KEY_FONT_SIZE, Math.max(8, Math.min(32, size))).apply();
    }

    public static int getTabSize() {
        return prefs().getInt(KEY_TAB_SIZE, 4);
    }

    public static void setTabSize(int size) {
        prefs().edit().putInt(KEY_TAB_SIZE, Math.max(2, Math.min(8, size))).apply();
    }

    public static boolean isWordWrapEnabled() {
        return prefs().getBoolean(KEY_WORD_WRAP, false);
    }

    public static void setWordWrapEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_WORD_WRAP, enabled).apply();
    }

    public static boolean isLineNumbersEnabled() {
        return prefs().getBoolean(KEY_LINE_NUMBERS, true);
    }

    public static void setLineNumbersEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_LINE_NUMBERS, enabled).apply();
    }

    public static boolean isDiagnosticsEnabled() {
        return prefs().getBoolean(KEY_SHOW_DIAGNOSTICS, true);
    }

    public static void setDiagnosticsEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_SHOW_DIAGNOSTICS, enabled).apply();
    }

    public static int getDefaultSdk() {
        return prefs().getInt(KEY_DEFAULT_SDK, DEFAULT_SDK);
    }

    public static void setDefaultSdk(int api) {
        prefs().edit().putInt(KEY_DEFAULT_SDK, api).apply();
    }

    public static String getBuildToolsVersion() {
        return prefs().getString(KEY_BUILD_TOOLS_VERSION, DEFAULT_BUILD_TOOLS);
    }

    public static void setBuildToolsVersion(String version) {
        prefs().edit().putString(KEY_BUILD_TOOLS_VERSION, version).apply();
    }

    public static String getSdkRepoBase() {
        if (prefs == null) {
            return DEFAULT_SDK_REPO_BASE;
        }
        String base = prefs.getString(KEY_SDK_REPO_BASE, DEFAULT_SDK_REPO_BASE);
        return base == null ? DEFAULT_SDK_REPO_BASE : base.replaceAll("/+$", "");
    }

    public static void setSdkRepoBase(String base) {
        prefs().edit().putString(KEY_SDK_REPO_BASE, base.replaceAll("/+$", "")).apply();
    }

    public static List<String> getRecentProjects() {
        String raw = prefs().getString(KEY_RECENT_PROJECTS, "");
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String entry : raw.split("\n")) {
            if (!entry.isEmpty()) {
                result.add(entry);
            }
        }
        return result;
    }

    public static void addRecentProject(String path) {
        if (prefs == null) {
            return;
        }
        List<String> projects = getRecentProjects();
        projects.remove(path);
        projects.add(0, path);
        while (projects.size() > 20) {
            projects.remove(projects.size() - 1);
        }
        prefs().edit().putString(KEY_RECENT_PROJECTS, String.join("\n", projects)).apply();
    }

    public static void removeRecentProject(String path) {
        List<String> projects = getRecentProjects();
        projects.remove(path);
        prefs().edit().putString(KEY_RECENT_PROJECTS, String.join("\n", projects)).apply();
    }
}
