package com.androidide.editor.language;

import android.os.Bundle;

import androidx.annotation.NonNull;

import com.androidide.core.IdePreferences;
import com.androidide.editor.completion.SymbolIndex;

import java.util.List;

import io.github.rosemoe.sora.lang.completion.CompletionCancelledException;
import io.github.rosemoe.sora.lang.completion.CompletionItemKind;
import io.github.rosemoe.sora.lang.completion.CompletionPublisher;
import io.github.rosemoe.sora.lang.completion.SimpleCompletionItem;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.widget.SymbolPairMatch;

/** Java language support: highlighting, indentation, symbol completion. */
public final class JavaLanguage extends IdeLanguage {

    private final SymbolIndex symbolIndex;

    public JavaLanguage(int tabSize, SymbolIndex symbolIndex) {
        super(new JavaAnalyzeManager(), new IndentFormatter(tabSize, false),
                buildSymbolPairs(), null);
        this.symbolIndex = symbolIndex;
    }

    @Override
    public void requireAutoComplete(@NonNull ContentReference content, @NonNull CharPosition position,
                                    @NonNull CompletionPublisher publisher,
                                    @NonNull Bundle extraArguments) throws CompletionCancelledException {
        publisher.checkCancelled();
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < content.getLineCount(); i++) {
            source.append(content.getLine(i).toString()).append('\n');
        }
        String prefix = SymbolIndex.prefixBefore(source.toString(), position.line, position.column);
        List<String> suggestions = symbolIndex.suggestionsFor(
                source.toString(), position.line, position.column, prefix);
        boolean matchLower = IdePreferences.isCompletionsMatchLower();
        boolean lowerPrefix = !prefix.isEmpty() && Character.isLowerCase(prefix.charAt(0));
        for (String item : suggestions) {
            publisher.checkCancelled();
            boolean isType = !item.isEmpty() && Character.isUpperCase(item.charAt(0));
            if (!matchLower && lowerPrefix && isType) {
                continue;
            }
            publisher.addItem(new SimpleCompletionItem(item,
                    isType ? "class / interface" : "symbol", prefix.length(), item)
                    .kind(isType ? CompletionItemKind.Class : CompletionItemKind.Variable));
        }
        publisher.updateList(true);
    }

    @Override
    protected io.github.rosemoe.sora.lang.format.Formatter createFormatter() {
        int indent = IdePreferences.isGoogleJavaStyle() ? 2 : IdePreferences.getTabSize();
        return new IndentFormatter(indent, false);
    }

    @Override
    public int getIndentAdvance(@NonNull ContentReference content, int line, int column) {
        String text = content.getLine(line).toString();
        int indent = super.getIndentAdvance(content, line, column);
        if (text.trim().endsWith("{")) {
            return indent;
        }
        return indent;
    }

    private static SymbolPairMatch buildSymbolPairs() {
        SymbolPairMatch pairs = new SymbolPairMatch.DefaultSymbolPairs();
        pairs.putPair('{', new SymbolPairMatch.SymbolPair("{", "}"));
        pairs.putPair('(', new SymbolPairMatch.SymbolPair("(", ")"));
        pairs.putPair('[', new SymbolPairMatch.SymbolPair("[", "]"));
        pairs.putPair('"', new SymbolPairMatch.SymbolPair("\"", "\""));
        pairs.putPair('\'', new SymbolPairMatch.SymbolPair("'", "'"));
        return pairs;
    }
}
