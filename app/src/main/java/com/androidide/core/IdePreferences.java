package com.androidide.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent IDE preferences and recent project list.
 *
 * <p>All preferences (including those edited through the AndroidX preference XML screens) live in
 * the same {@code androidide_prefs} file so Java code and XML preferences never diverge. Existing
 * keys and defaults are preserved for seamless upgrades.</p>
 */
public final class IdePreferences {

    public static final String PREF_NAME = "androidide_prefs";

    // Existing keys — keep unchanged for migration.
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

    // General / project behavior.
    public static final String KEY_OPEN_LAST_PROJECT = "open_last_project";
    public static final String KEY_CONFIRM_PROJECT_OPEN = "confirm_project_open";
    public static final String KEY_USE_SYSTEM_SHELL = "use_system_shell";

    // Editor — Common (mirrors reference EditorPreferences keys where practical).
    public static final String KEY_EDITOR_COLOR_SCHEME = "editor_color_scheme"; // system, light, dark
    public static final String KEY_EDITOR_FONT_LIGATURES = "editor_font_ligatures";
    public static final String KEY_EDITOR_USE_CUSTOM_FONT = "editor_use_custom_font";
    public static final String KEY_EDITOR_USE_SOFT_TAB = "editor_use_soft_tab";
    public static final String KEY_EDITOR_USE_MAGNIFIER = "editor_use_magnifier";
    public static final String KEY_EDITOR_USE_ICU = "editor_use_icu";
    public static final String KEY_EDITOR_AUTO_SAVE = "editor_auto_save";
    public static final String KEY_EDITOR_VISIBLE_PASSWORD = "editor_visible_password";
    public static final String KEY_EDITOR_DELETE_EMPTY_LINES = "editor_delete_empty_lines";
    public static final String KEY_EDITOR_DELETE_TABS = "editor_delete_tabs";
    public static final String KEY_EDITOR_STICKY_SCROLL = "editor_sticky_scroll";
    public static final String KEY_EDITOR_PIN_LINE_NUMBERS = "editor_pin_line_numbers";
    public static final String KEY_EDITOR_HIGHLIGHT_CURRENT_LINE = "editor_highlight_current_line";
    public static final String KEY_EDITOR_CURSOR_ANIMATION = "editor_cursor_animation";
    public static final String KEY_EDITOR_COMPLETIONS_MATCH_LOWER = "editor_completions_match_lower";
    public static final String KEY_EDITOR_WS_LEADING = "editor_ws_leading";
    public static final String KEY_EDITOR_WS_TRAILING = "editor_ws_trailing";
    public static final String KEY_EDITOR_WS_INNER = "editor_ws_inner";
    public static final String KEY_EDITOR_WS_EMPTY_LINE = "editor_ws_empty_line";
    public static final String KEY_EDITOR_LINE_BREAK = "editor_line_break";

    // Java preferences.
    public static final String KEY_JAVA_GOOGLE_CODE_STYLE = "java_google_code_style";
    public static final String KEY_JAVA_DIAGNOSTICS_ENABLED = "java_diagnostics_enabled";

    // XML formatting preferences (15 options from the reference XMLPreferencesScreen).
    public static final String KEY_XML_TRIM_FINAL_NEW_LINE = "xml_trim_final_new_line";
    public static final String KEY_XML_INSERT_FINAL_NEW_LINE = "xml_insert_final_new_line";
    public static final String KEY_XML_SPLIT_ATTRIBUTES = "xml_split_attributes";
    public static final String KEY_XML_JOIN_CDATA_LINES = "xml_join_cdata_lines";
    public static final String KEY_XML_JOIN_COMMENT_LINES = "xml_join_comment_lines";
    public static final String KEY_XML_JOIN_CONTENT_LINES = "xml_join_content_lines";
    public static final String KEY_XML_SPACE_BEFORE_EMPTY_CLOSE_TAG = "xml_space_before_empty_close_tag";
    public static final String KEY_XML_PRESERVE_EMPTY_CONTENT = "xml_preserve_empty_content";
    public static final String KEY_XML_PRESERVE_ATTRIBUTE_LINE_BREAKS = "xml_preserve_attribute_line_breaks";
    public static final String KEY_XML_CLOSING_BRACKET_NEW_LINE = "xml_closing_bracket_new_line";
    public static final String KEY_XML_TRIM_TRAILING_WHITESPACE = "xml_trim_trailing_whitespace";
    public static final String KEY_XML_MAX_LINE_WIDTH = "xml_max_line_width";
    public static final String KEY_XML_PRESERVED_NEW_LINES = "xml_preserved_new_lines";
    public static final String KEY_XML_SPLIT_ATTRIBUTES_INDENT_SIZE = "xml_split_attributes_indent_size";
    public static final String KEY_XML_EMPTY_ELEMENTS_BEHAVIOR = "xml_empty_elements_behavior";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    public static final String COLOR_SCHEME_SYSTEM = "system";
    public static final String COLOR_SCHEME_LIGHT = "light";
    public static final String COLOR_SCHEME_DARK = "dark";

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

    public static boolean isInitialized() {
        return prefs != null;
    }

    private static SharedPreferences prefs() {
        if (prefs == null) {
            throw new IllegalStateException("IdePreferences.init(Context) has not been called");
        }
        return prefs;
    }

    private static boolean bool(String key, boolean def) {
        return prefs().getBoolean(key, def);
    }

    private static void putBool(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
    }

    private static int integer(String key, int def) {
        try {
            return prefs().getInt(key, def);
        } catch (ClassCastException stringValue) {
            try {
                return Integer.parseInt(string(key, String.valueOf(def)));
            } catch (NumberFormatException ignored) {
                return def;
            }
        }
    }

    private static void putInt(String key, int value) {
        prefs().edit().putInt(key, value).apply();
    }

    private static String string(String key, String def) {
        String value = prefs().getString(key, def);
        return value == null ? def : value;
    }

    public static boolean isSetupComplete() {
        return bool(KEY_SETUP_COMPLETE, false);
    }

    public static void setSetupComplete(boolean complete) {
        putBool(KEY_SETUP_COMPLETE, complete);
    }

    public static String getTheme() {
        return string(KEY_THEME, THEME_SYSTEM);
    }

    public static void setTheme(String theme) {
        prefs().edit().putString(KEY_THEME, theme).apply();
    }

    /** Font size as a float; tolerates legacy integer values written by earlier versions. */
    public static float getEditorFontSize() {
        try {
            return prefs().getFloat(KEY_FONT_SIZE, 14f);
        } catch (ClassCastException legacyInt) {
            return prefs().getInt(KEY_FONT_SIZE, 14);
        }
    }

    public static void setEditorFontSize(float size) {
        prefs().edit().putFloat(KEY_FONT_SIZE, Math.max(6f, Math.min(32f, size))).apply();
    }

    public static int getFontSize() {
        return Math.round(getEditorFontSize());
    }

    public static void setFontSize(int size) {
        setEditorFontSize(size);
    }

    public static int getTabSize() {
        return integer(KEY_TAB_SIZE, 4);
    }

    public static void setTabSize(int size) {
        putInt(KEY_TAB_SIZE, Math.max(2, Math.min(8, size)));
    }

    public static boolean isWordWrapEnabled() {
        return bool(KEY_WORD_WRAP, false);
    }

    public static void setWordWrapEnabled(boolean enabled) {
        putBool(KEY_WORD_WRAP, enabled);
    }

    public static boolean isLineNumbersEnabled() {
        return bool(KEY_LINE_NUMBERS, true);
    }

    public static void setLineNumbersEnabled(boolean enabled) {
        putBool(KEY_LINE_NUMBERS, enabled);
    }

    public static boolean isDiagnosticsEnabled() {
        return bool(KEY_SHOW_DIAGNOSTICS, true);
    }

    public static void setDiagnosticsEnabled(boolean enabled) {
        putBool(KEY_SHOW_DIAGNOSTICS, enabled);
    }

    public static boolean isOpenLastProject() {
        return bool(KEY_OPEN_LAST_PROJECT, true);
    }

    public static boolean isConfirmProjectOpen() {
        return bool(KEY_CONFIRM_PROJECT_OPEN, false);
    }

    public static boolean isUseSystemShell() {
        return bool(KEY_USE_SYSTEM_SHELL, true);
    }

    public static String getEditorColorScheme() {
        return string(KEY_EDITOR_COLOR_SCHEME, COLOR_SCHEME_SYSTEM);
    }

    public static boolean isFontLigaturesEnabled() {
        return bool(KEY_EDITOR_FONT_LIGATURES, true);
    }

    public static boolean isUseCustomFont() {
        return bool(KEY_EDITOR_USE_CUSTOM_FONT, true);
    }

    public static boolean isUseSoftTab() {
        return bool(KEY_EDITOR_USE_SOFT_TAB, true);
    }

    public static boolean isUseMagnifier() {
        return bool(KEY_EDITOR_USE_MAGNIFIER, true);
    }

    public static boolean isUseIcu() {
        return bool(KEY_EDITOR_USE_ICU, false);
    }

    public static boolean isAutoSaveEnabled() {
        return bool(KEY_EDITOR_AUTO_SAVE, false);
    }

    public static boolean isVisiblePasswordFlag() {
        return bool(KEY_EDITOR_VISIBLE_PASSWORD, true);
    }

    public static boolean isDeleteEmptyLines() {
        return bool(KEY_EDITOR_DELETE_EMPTY_LINES, true);
    }

    public static boolean isDeleteTabsOnBackspace() {
        return bool(KEY_EDITOR_DELETE_TABS, true);
    }

    public static boolean isStickyScrollEnabled() {
        return bool(KEY_EDITOR_STICKY_SCROLL, false);
    }

    public static boolean isPinLineNumbers() {
        return bool(KEY_EDITOR_PIN_LINE_NUMBERS, true);
    }

    public static boolean isHighlightCurrentLine() {
        return bool(KEY_EDITOR_HIGHLIGHT_CURRENT_LINE, true);
    }

    public static boolean isCursorAnimationEnabled() {
        return bool(KEY_EDITOR_CURSOR_ANIMATION, false);
    }

    public static boolean isCompletionsMatchLower() {
        return bool(KEY_EDITOR_COMPLETIONS_MATCH_LOWER, false);
    }

    public static int getNonPrintablePaintingFlags() {
        int flags = 0;
        if (bool(KEY_EDITOR_WS_LEADING, false)) {
            flags |= 1; // CodeEditor.FLAG_DRAW_WHITESPACE_LEADING
        }
        if (bool(KEY_EDITOR_WS_TRAILING, false)) {
            flags |= 2; // CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING
        }
        if (bool(KEY_EDITOR_WS_INNER, false)) {
            flags |= 4; // CodeEditor.FLAG_DRAW_WHITESPACE_INNER
        }
        if (bool(KEY_EDITOR_WS_EMPTY_LINE, false)) {
            flags |= 8; // CodeEditor.FLAG_DRAW_WHITESPACE_FOR_EMPTY_LINE
        }
        if (bool(KEY_EDITOR_LINE_BREAK, false)) {
            flags |= 16; // CodeEditor.FLAG_DRAW_LINE_SEPARATOR
        }
        return flags;
    }

    public static boolean isGoogleJavaStyle() {
        return bool(KEY_JAVA_GOOGLE_CODE_STYLE, true);
    }

    public static boolean isJavaDiagnosticsEnabled() {
        return bool(KEY_JAVA_DIAGNOSTICS_ENABLED, true);
    }

    public static boolean isXmlTrimFinalNewLine() {
        return bool(KEY_XML_TRIM_FINAL_NEW_LINE, false);
    }

    public static boolean isXmlInsertFinalNewLine() {
        return bool(KEY_XML_INSERT_FINAL_NEW_LINE, true);
    }

    public static boolean isXmlSplitAttributes() {
        return bool(KEY_XML_SPLIT_ATTRIBUTES, true);
    }

    public static boolean isXmlJoinCDataLines() {
        return bool(KEY_XML_JOIN_CDATA_LINES, false);
    }

    public static boolean isXmlJoinCommentLines() {
        return bool(KEY_XML_JOIN_COMMENT_LINES, true);
    }

    public static boolean isXmlJoinContentLines() {
        return bool(KEY_XML_JOIN_CONTENT_LINES, false);
    }

    public static boolean isXmlSpaceBeforeEmptyCloseTag() {
        return bool(KEY_XML_SPACE_BEFORE_EMPTY_CLOSE_TAG, true);
    }

    public static boolean isXmlPreserveEmptyContent() {
        return bool(KEY_XML_PRESERVE_EMPTY_CONTENT, true);
    }

    public static boolean isXmlPreserveAttributeLineBreaks() {
        return bool(KEY_XML_PRESERVE_ATTRIBUTE_LINE_BREAKS, true);
    }

    public static boolean isXmlClosingBracketNewLine() {
        return bool(KEY_XML_CLOSING_BRACKET_NEW_LINE, false);
    }

    public static boolean isXmlTrimTrailingWhitespace() {
        return bool(KEY_XML_TRIM_TRAILING_WHITESPACE, true);
    }

    public static int getXmlMaxLineWidth() {
        return integer(KEY_XML_MAX_LINE_WIDTH, 80);
    }

    public static int getXmlPreservedNewLines() {
        return integer(KEY_XML_PRESERVED_NEW_LINES, 2);
    }

    public static int getXmlSplitAttributesIndentSize() {
        return integer(KEY_XML_SPLIT_ATTRIBUTES_INDENT_SIZE, 2);
    }

    public static String getXmlEmptyElementsBehavior() {
        return string(KEY_XML_EMPTY_ELEMENTS_BEHAVIOR, "Collapse");
    }

    public static int getDefaultSdk() {
        return integer(KEY_DEFAULT_SDK, DEFAULT_SDK);
    }

    public static void setDefaultSdk(int api) {
        putInt(KEY_DEFAULT_SDK, api);
    }

    public static String getBuildToolsVersion() {
        return string(KEY_BUILD_TOOLS_VERSION, DEFAULT_BUILD_TOOLS);
    }

    public static void setBuildToolsVersion(String version) {
        prefs().edit().putString(KEY_BUILD_TOOLS_VERSION, version).apply();
    }

    public static String getSdkRepoBase() {
        if (prefs == null) {
            return DEFAULT_SDK_REPO_BASE;
        }
        String base = string(KEY_SDK_REPO_BASE, DEFAULT_SDK_REPO_BASE);
        return base.replaceAll("/+$", "");
    }

    public static void setSdkRepoBase(String base) {
        prefs().edit().putString(KEY_SDK_REPO_BASE, base.replaceAll("/+$", "")).apply();
    }

    public static List<String> getRecentProjects() {
        String raw = prefs == null ? "" : prefs.getString(KEY_RECENT_PROJECTS, "");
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
