package com.androidide.editor.language;

import android.os.Bundle;

import androidx.annotation.NonNull;

import com.androidide.core.IdePreferences;

import io.github.rosemoe.sora.lang.Language;
import io.github.rosemoe.sora.lang.analysis.AnalyzeManager;
import io.github.rosemoe.sora.lang.completion.CompletionCancelledException;
import io.github.rosemoe.sora.lang.completion.CompletionPublisher;
import io.github.rosemoe.sora.lang.format.Formatter;
import io.github.rosemoe.sora.lang.smartEnter.NewlineHandler;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.widget.SymbolPairMatch;

/** Common base for our Java and XML Sora languages. */
public abstract class IdeLanguage implements Language {

    protected final AnalyzeManager analyzeManager;
    protected Formatter formatter;
    protected final SymbolPairMatch symbolPairs;
    protected final NewlineHandler[] newlineHandlers;

    protected IdeLanguage(AnalyzeManager analyzeManager, Formatter formatter,
                          SymbolPairMatch symbolPairs, NewlineHandler[] newlineHandlers) {
        this.analyzeManager = analyzeManager;
        this.formatter = formatter;
        this.symbolPairs = symbolPairs;
        this.newlineHandlers = newlineHandlers;
    }

    /** Creates a fresh formatter honoring the current preferences. */
    protected Formatter createFormatter() {
        return new IndentFormatter(IdePreferences.getTabSize(), false);
    }

    /** Called when formatting/indentation preferences change. */
    public void onPreferencesChanged() {
        Formatter old = formatter;
        formatter = createFormatter();
        if (old != null) {
            old.destroy();
        }
    }

    @NonNull
    @Override
    public AnalyzeManager getAnalyzeManager() {
        return analyzeManager;
    }

    @Override
    public int getInterruptionLevel() {
        return INTERRUPTION_LEVEL_SLIGHT;
    }

    @Override
    public void requireAutoComplete(@NonNull ContentReference content, @NonNull CharPosition position,
                                    @NonNull CompletionPublisher publisher,
                                    @NonNull Bundle extraArguments) throws CompletionCancelledException {
        publisher.checkCancelled();
    }

    @Override
    public int getIndentAdvance(@NonNull ContentReference content, int line, int column) {
        String text = content.getLine(line).toString();
        if (column > text.length()) {
            column = text.length();
        }
        int indent = 0;
        for (int i = 0; i < column; i++) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t') {
                indent++;
            } else {
                break;
            }
        }
        int step = IdePreferences.isGoogleJavaStyle() ? 2 : IdePreferences.getTabSize();
        if (column > 0 && text.charAt(column - 1) == '{') {
            indent += step;
        }
        return indent;
    }

    @Override
    public boolean useTab() {
        return !IdePreferences.isUseSoftTab();
    }

    @NonNull
    @Override
    public Formatter getFormatter() {
        return formatter;
    }

    @Override
    public SymbolPairMatch getSymbolPairs() {
        return symbolPairs;
    }

    @Override
    public NewlineHandler[] getNewlineHandlers() {
        return newlineHandlers;
    }

    @Override
    public void destroy() {
        analyzeManager.destroy();
        if (formatter != null) {
            formatter.destroy();
        }
    }
}
