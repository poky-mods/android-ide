package com.androidide.editor.language;

import android.os.Bundle;

import androidx.annotation.NonNull;

import com.androidide.core.ProjectInfo;
import com.androidide.editor.completion.AndroidResourceCompletion;

import java.io.File;
import java.util.List;

import io.github.rosemoe.sora.lang.completion.CompletionCancelledException;
import io.github.rosemoe.sora.lang.completion.CompletionItemKind;
import io.github.rosemoe.sora.lang.completion.CompletionPublisher;
import io.github.rosemoe.sora.lang.completion.SimpleCompletionItem;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.widget.SymbolPairMatch;

/** XML language support with Android resource and attribute completion. */
public final class XmlLanguage extends IdeLanguage {

    private final File projectRoot;
    private final ProjectInfo projectInfo;

    public XmlLanguage(int tabSize, File projectRoot, ProjectInfo projectInfo) {
        super(new XmlAnalyzeManager(), new IndentFormatter(tabSize, true),
                buildSymbolPairs(), null);
        this.projectRoot = projectRoot;
        this.projectInfo = projectInfo;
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
        String text = source.toString();
        String[] lines = text.split("\\R", -1);
        String line = position.line < lines.length ? lines[position.line] : "";
        int end = Math.min(position.column, line.length());
        int start = end;
        while (start > 0 && (Character.isLetterOrDigit(line.charAt(start - 1))
                || line.charAt(start - 1) == ':' || line.charAt(start - 1) == '_'
                || line.charAt(start - 1) == '.' || line.charAt(start - 1) == '@'
                || line.charAt(start - 1) == '/')) {
            start--;
        }
        int prefixLength = end - start;
        List<String> suggestions = AndroidResourceCompletion.getCompletionsForPrefix(
                text, position.line, position.column, projectRoot, projectInfo);
        for (String item : suggestions) {
            publisher.checkCancelled();
            publisher.addItem(new SimpleCompletionItem(item,
                    item.startsWith("android:") ? "attribute" : "resource",
                    prefixLength, item).kind(item.startsWith("@")
                            ? CompletionItemKind.Reference : CompletionItemKind.Property));
        }
        publisher.updateList(true);
    }

    @Override
    protected io.github.rosemoe.sora.lang.format.Formatter createFormatter() {
        return new IdeXmlFormatter();
    }

    private static SymbolPairMatch buildSymbolPairs() {
        SymbolPairMatch pairs = new SymbolPairMatch.DefaultSymbolPairs();
        pairs.putPair('"', new SymbolPairMatch.SymbolPair("\"", "\""));
        pairs.putPair('\'', new SymbolPairMatch.SymbolPair("'", "'"));
        pairs.putPair('<', new SymbolPairMatch.SymbolPair("<", ">"));
        return pairs;
    }
}
