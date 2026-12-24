package com.androidide.editor.scheme;

import android.content.Context;
import android.graphics.Color;

import androidx.annotation.NonNull;

import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;

/** AndroidIDE-inspired color scheme with dedicated IDs for Java and XML tokens. */
public final class SchemeAndroidIDE extends EditorColorScheme {

    public static final int KEYWORD = 100;
    public static final int TYPE = 101;
    public static final int STRING = 102;
    public static final int NUMBER = 103;
    public static final int COMMENT = 104;
    public static final int ANNOTATION = 105;
    public static final int IDENTIFIER = 106;
    public static final int OPERATOR = 107;
    public static final int TAG_NAME = 108;
    public static final int ATTRIBUTE_NAME = 109;
    public static final int ATTRIBUTE_VALUE = 110;
    public static final int XML_DECL = 111;
    public static final int PLAIN_TEXT = 112;

    private final boolean dark;

    public SchemeAndroidIDE(@NonNull Context context, boolean dark) {
        super(context);
        this.dark = dark;
        applyDefault();
        applyIdeColors();
    }

    public boolean isDark() {
        return dark;
    }

    private void applyIdeColors() {
        if (dark) {
            setColor(WHOLE_BACKGROUND, Color.parseColor("#1E1E1E"));
            setColor(TEXT_NORMAL, Color.parseColor("#D4D4D4"));
            setColor(LINE_NUMBER, Color.parseColor("#858585"));
            setColor(LINE_NUMBER_BACKGROUND, Color.parseColor("#1E1E1E"));
            setColor(LINE_NUMBER_CURRENT, Color.parseColor("#C6C6C6"));
            setColor(LINE_DIVIDER, Color.parseColor("#2B2B2B"));
            setColor(CURRENT_LINE, Color.parseColor("#2A2D2E"));
            setColor(SELECTED_TEXT_BACKGROUND, Color.parseColor("#264F78"));
            setColor(SELECTION_HANDLE, Color.parseColor("#5288C1"));
            setColor(SCROLL_BAR_THUMB, Color.parseColor("#424242"));
            setColor(SCROLL_BAR_TRACK, Color.parseColor("#1E1E1E"));
            setColor(BLOCK_LINE, Color.parseColor("#333333"));
            setColor(BLOCK_LINE_CURRENT, Color.parseColor("#707070"));
            setColor(COMPLETION_WND_BACKGROUND, Color.parseColor("#252526"));
            setColor(COMPLETION_WND_TEXT_PRIMARY, Color.parseColor("#D4D4D4"));
            setColor(COMPLETION_WND_TEXT_SECONDARY, Color.parseColor("#9CDCFE"));
            setColor(COMPLETION_WND_ITEM_CURRENT, Color.parseColor("#094771"));
            setColor(PROBLEM_ERROR, Color.parseColor("#F14C4C"));
            setColor(PROBLEM_WARNING, Color.parseColor("#CCA700"));
            setColor(PROBLEM_TYPO, Color.parseColor("#3794FF"));
            setColor(KEYWORD, Color.parseColor("#569CD6"));
            setColor(TYPE, Color.parseColor("#4EC9B0"));
            setColor(STRING, Color.parseColor("#CE9178"));
            setColor(NUMBER, Color.parseColor("#B5CEA8"));
            setColor(COMMENT, Color.parseColor("#6A9955"));
            setColor(ANNOTATION, Color.parseColor("#DCDCAA"));
            setColor(IDENTIFIER, Color.parseColor("#9CDCFE"));
            setColor(OPERATOR, Color.parseColor("#D4D4D4"));
            setColor(TAG_NAME, Color.parseColor("#569CD6"));
            setColor(ATTRIBUTE_NAME, Color.parseColor("#9CDCFE"));
            setColor(ATTRIBUTE_VALUE, Color.parseColor("#CE9178"));
            setColor(XML_DECL, Color.parseColor("#C586C0"));
            setColor(PLAIN_TEXT, Color.parseColor("#D4D4D4"));
        } else {
            setColor(WHOLE_BACKGROUND, Color.parseColor("#FFFFFF"));
            setColor(TEXT_NORMAL, Color.parseColor("#1E1E1E"));
            setColor(LINE_NUMBER, Color.parseColor("#999999"));
            setColor(LINE_NUMBER_BACKGROUND, Color.parseColor("#F7F7F7"));
            setColor(LINE_NUMBER_CURRENT, Color.parseColor("#333333"));
            setColor(LINE_DIVIDER, Color.parseColor("#E5E5E5"));
            setColor(CURRENT_LINE, Color.parseColor("#F0F4F8"));
            setColor(SELECTED_TEXT_BACKGROUND, Color.parseColor("#ADD6FF"));
            setColor(SELECTION_HANDLE, Color.parseColor("#0078D7"));
            setColor(SCROLL_BAR_THUMB, Color.parseColor("#C1C1C1"));
            setColor(SCROLL_BAR_TRACK, Color.parseColor("#F5F5F5"));
            setColor(BLOCK_LINE, Color.parseColor("#E0E0E0"));
            setColor(BLOCK_LINE_CURRENT, Color.parseColor("#999999"));
            setColor(COMPLETION_WND_BACKGROUND, Color.parseColor("#FAFAFA"));
            setColor(COMPLETION_WND_TEXT_PRIMARY, Color.parseColor("#1E1E1E"));
            setColor(COMPLETION_WND_TEXT_SECONDARY, Color.parseColor("#795E26"));
            setColor(COMPLETION_WND_ITEM_CURRENT, Color.parseColor("#CCE8FF"));
            setColor(PROBLEM_ERROR, Color.parseColor("#E51400"));
            setColor(PROBLEM_WARNING, Color.parseColor("#BF8803"));
            setColor(PROBLEM_TYPO, Color.parseColor("#1A85FF"));
            setColor(KEYWORD, Color.parseColor("#0000FF"));
            setColor(TYPE, Color.parseColor("#267F99"));
            setColor(STRING, Color.parseColor("#A31515"));
            setColor(NUMBER, Color.parseColor("#098658"));
            setColor(COMMENT, Color.parseColor("#008000"));
            setColor(ANNOTATION, Color.parseColor("#795E26"));
            setColor(IDENTIFIER, Color.parseColor("#001080"));
            setColor(OPERATOR, Color.parseColor("#1E1E1E"));
            setColor(TAG_NAME, Color.parseColor("#800000"));
            setColor(ATTRIBUTE_NAME, Color.parseColor("#E50000"));
            setColor(ATTRIBUTE_VALUE, Color.parseColor("#0000FF"));
            setColor(XML_DECL, Color.parseColor("#AF00DB"));
            setColor(PLAIN_TEXT, Color.parseColor("#1E1E1E"));
        }
    }
}
