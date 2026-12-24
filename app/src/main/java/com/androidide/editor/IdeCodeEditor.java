package com.androidide.editor;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;

import androidx.annotation.Nullable;

import com.androidide.core.IdePreferences;
import com.androidide.editor.completion.SymbolIndex;
import com.androidide.editor.diagnostic.DiagnosticRegistry;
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

    public IdeCodeEditor(Context context) {
        this(context, null);
    }

    public IdeCodeEditor(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.symbolIndex = new SymbolIndex();
        configure();
    }

    private void configure() {
        SchemeAndroidIDE scheme = new SchemeAndroidIDE(getContext(),
                !IdePreferences.THEME_LIGHT.equals(IdePreferences.getTheme()));
        setColorScheme(scheme);
        setTypefaceText(Typeface.createFromAsset(getContext().getAssets(), "fonts/jetbrains-mono.ttf"));
        setTextSize(IdePreferences.getFontSize());
        setTabWidth(IdePreferences.getTabSize());
        setLineNumberEnabled(IdePreferences.isLineNumbersEnabled());
        setWordwrap(IdePreferences.isWordWrapEnabled());
        setHighlightCurrentLine(true);
        setCursorAnimationEnabled(false);

        EditorAutoCompletion completion = getComponent(EditorAutoCompletion.class);
        if (completion != null) {
            completion.setAdapter(new DefaultCompletionItemAdapter());
            completion.setEnabled(true);
        }

        subscribeEvent(ContentChangeEvent.class, (event, unsubscribe) -> {
            if (!applyingDocument && documentListener != null) {
                documentListener.onContentChanged(getText().toString(), true);
            }
        });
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

    public void applyPreferences() {
        setTextSize(IdePreferences.getFontSize());
        setTabWidth(IdePreferences.getTabSize());
        setLineNumberEnabled(IdePreferences.isLineNumbersEnabled());
        setWordwrap(IdePreferences.isWordWrapEnabled());
        boolean dark = !IdePreferences.THEME_LIGHT.equals(IdePreferences.getTheme());
        if (!(getColorScheme() instanceof SchemeAndroidIDE)
                || ((SchemeAndroidIDE) getColorScheme()).isDark() != dark) {
            setColorScheme(new SchemeAndroidIDE(getContext(), dark));
        }
    }

    public void openDocument(File file, String content) {
        applyingDocument = true;
        try {
            currentFile = file;
            Language language = createLanguage(file);
            setEditorLanguage(language);
            setText(content);
            setSelection(0, 0);
        } finally {
            applyingDocument = false;
        }
    }

    public File getCurrentFile() {
        return currentFile;
    }

    public String getDocumentText() {
        return getText().toString();
    }

    public void requestCompletion() {
        EditorAutoCompletion completion = getComponent(EditorAutoCompletion.class);
        if (completion != null) {
            completion.requireCompletion();
        }
    }

    private Language createLanguage(File file) {
        String kind = ProjectScanner.languageForFile(file);
        if ("java".equals(kind)) {
            return new JavaLanguage(IdePreferences.getTabSize(), symbolIndex);
        }
        if ("xml".equals(kind)) {
            com.androidide.core.ProjectInfo info =
                    com.androidide.core.IdeApplication.getWorkspace().getInfo();
            return new XmlLanguage(IdePreferences.getTabSize(),
                    com.androidide.core.IdeApplication.getWorkspace().getRootDir(), info);
        }
        return null;
    }
}
