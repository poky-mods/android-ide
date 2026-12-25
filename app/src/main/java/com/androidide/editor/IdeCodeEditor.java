package com.androidide.editor;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.Nullable;

import com.androidide.core.IdePreferences;
import com.androidide.core.UiTheme;
import com.androidide.editor.completion.SymbolIndex;
import com.androidide.editor.diagnostic.DiagnosticRegistry;
import com.androidide.editor.language.IdeLanguage;
import com.androidide.editor.language.JavaLanguage;
import com.androidide.editor.language.XmlLanguage;
import com.androidide.editor.scheme.SchemeAndroidIDE;
import com.androidide.project.ProjectScanner;

import java.io.File;

import io.github.rosemoe.sora.event.ContentChangeEvent;
import io.github.rosemoe.sora.lang.Language;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.component.DefaultCompletionItemAdapter;
import io.github.rosemoe.sora.widget.component.EditorAutoCompletion;
import io.github.rosemoe.sora.widget.component.Magnifier;

/** Configured Sora code editor shared by all editor tabs. */
public final class IdeCodeEditor extends CodeEditor {

    public interface DocumentListener {
        void onContentChanged(String text, boolean modified);
    }

    private File currentFile;
    private DocumentListener documentListener;
    private boolean applyingDocument;
    private final SymbolIndex symbolIndex;
    private final DiagnosticRegistry diagnosticRegistry = new DiagnosticRegistry();
    private Typeface jetbrainsMono;

    public IdeCodeEditor(Context context) {
        this(context, null);
    }

    public IdeCodeEditor(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.symbolIndex = new SymbolIndex();
        configure();
    }

    private void configure() {
        subscribeEvent(ContentChangeEvent.class, (event, unsubscribe) -> {
            if (!applyingDocument && documentListener != null) {
                documentListener.onContentChanged(getText().toString(), true);
            }
        });
        applyPreferences();
    }

    public SymbolIndex getSymbolIndex() {
        return symbolIndex;
    }

    public DiagnosticRegistry getDiagnosticRegistry() {
        return diagnosticRegistry;
    }

    public void setDocumentListener(DocumentListener listener) {
        this.documentListener = listener;
    }

    /** Applies every editor preference to the live Sora widget. */
    public void applyPreferences() {
        setTextSize(IdePreferences.getEditorFontSize());
        setTabWidth(IdePreferences.getTabSize());
        setLineNumberEnabled(IdePreferences.isLineNumbersEnabled());
        setPinLineNumber(IdePreferences.isPinLineNumbers());
        setWordwrap(IdePreferences.isWordWrapEnabled());
        setHighlightCurrentLine(IdePreferences.isHighlightCurrentLine());
        setCursorAnimationEnabled(IdePreferences.isCursorAnimationEnabled());
        setLigatureEnabled(IdePreferences.isFontLigaturesEnabled());
        setNonPrintablePaintingFlags(IdePreferences.getNonPrintablePaintingFlags());
        setInputType(createInputTypeFlags());

        Typeface font = getEditorTypeface();
        setTypefaceText(font);
        setTypefaceLineNumber(font);

        Magnifier magnifier = getComponent(Magnifier.class);
        if (magnifier != null) {
            magnifier.setEnabled(IdePreferences.isUseMagnifier());
        }

        getProps().useICULibToSelectWords = IdePreferences.isUseIcu();
        getProps().stickyScroll = IdePreferences.isStickyScrollEnabled();
        getProps().deleteEmptyLineFast = IdePreferences.isDeleteEmptyLines();
        getProps().deleteMultiSpaces = IdePreferences.isDeleteTabsOnBackspace()
                ? -1 : 1;

        EditorAutoCompletion completion = getComponent(EditorAutoCompletion.class);
        if (completion != null) {
            completion.setAdapter(new DefaultCompletionItemAdapter());
            completion.setEnabled(true);
        }

        applyColorScheme();
        refreshLanguage();
    }

    private void applyColorScheme() {
        boolean dark;
        String scheme = IdePreferences.getEditorColorScheme();
        if (IdePreferences.COLOR_SCHEME_LIGHT.equals(scheme)) {
            dark = false;
        } else if (IdePreferences.COLOR_SCHEME_DARK.equals(scheme)) {
            dark = true;
        } else {
            dark = UiTheme.isDark(getContext());
        }
        if (!(getColorScheme() instanceof SchemeAndroidIDE)
                || ((SchemeAndroidIDE) getColorScheme()).isDark() != dark) {
            setColorScheme(new SchemeAndroidIDE(getContext(), dark));
        }
    }

    private Typeface getEditorTypeface() {
        if (!IdePreferences.isUseCustomFont()) {
            return Typeface.MONOSPACE;
        }
        if (jetbrainsMono == null) {
            jetbrainsMono = Typeface.createFromAsset(getContext().getAssets(),
                    "fonts/jetbrains-mono.ttf");
        }
        return jetbrainsMono;
    }

    private static int createInputTypeFlags() {
        int flags = EditorInfo.TYPE_CLASS_TEXT
                | EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE
                | EditorInfo.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        if (IdePreferences.isVisiblePasswordFlag()) {
            flags |= InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
        }
        return flags;
    }

    public void openDocument(File file, String content) {
        applyingDocument = true;
        try {
            currentFile = file;
            setEditorLanguage(createLanguage(file));
            setText(content);
            setSelection(0, 0);
        } finally {
            applyingDocument = false;
        }
    }

    /** Rebuilds the language instance so tab size, soft tabs and style preferences take effect. */
    public void refreshLanguage() {
        if (currentFile != null) {
            setEditorLanguage(createLanguage(currentFile));
        }
    }

    public File getCurrentFile() {
        return currentFile;
    }

    public String getDocumentText() {
        return getText().toString();
    }

    public int getCursorLine() {
        return getCursor().getLeft().line;
    }

    public int getCursorColumn() {
        return getCursor().getLeft().column;
    }

    public void requestCompletion() {
        EditorAutoCompletion completion = getComponent(EditorAutoCompletion.class);
        if (completion != null) {
            completion.requireCompletion();
        }
    }

    private Language createLanguage(File file) {
        int tabSize = IdePreferences.getTabSize();
        String kind = ProjectScanner.languageForFile(file);
        if ("java".equals(kind)) {
            return new JavaLanguage(tabSize, symbolIndex);
        }
        if ("xml".equals(kind)) {
            com.androidide.core.ProjectInfo info =
                    com.androidide.core.IdeApplication.getWorkspace().getInfo();
            return new XmlLanguage(tabSize,
                    com.androidide.core.IdeApplication.getWorkspace().getRootDir(), info);
        }
        return null;
    }

    /** Convenience accessor for language implementations. */
    public static boolean useSoftTabs() {
        return IdePreferences.isUseSoftTab();
    }

    /** Called by the host activity when formatting preferences change. */
    public void onLanguagePreferencesChanged() {
        if (getEditorLanguage() instanceof IdeLanguage) {
            ((IdeLanguage) getEditorLanguage()).onPreferencesChanged();
        }
    }
}
