package com.androidide.editor.language;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.androidide.core.IdePreferences;

import java.util.ArrayList;
import java.util.List;

import io.github.rosemoe.sora.lang.analysis.AnalyzeManager;
import io.github.rosemoe.sora.lang.analysis.StyleReceiver;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticDetail;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticsContainer;
import io.github.rosemoe.sora.lang.styling.Span;
import io.github.rosemoe.sora.lang.styling.Spans;
import io.github.rosemoe.sora.lang.styling.Styles;
import io.github.rosemoe.sora.lang.styling.TextStyle;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.ContentReference;

/**
 * Full-document incremental-ish analyzer: re-lexes on edits (fast for typical
 * source files) and produces Sora spans plus structural diagnostics.
 */
public abstract class TokenAnalyzer implements AnalyzeManager {

    protected StyleReceiver receiver;
    protected ContentReference content;
    private final DiagnosticsContainer diagnostics = new DiagnosticsContainer();

    @Override
    public void setReceiver(@Nullable StyleReceiver receiver) {
        this.receiver = receiver;
    }

    @Override
    public void reset(@NonNull ContentReference content, @NonNull Bundle extraArguments) {
        this.content = content;
        rerun();
    }

    @Override
    public void insert(@NonNull CharPosition start, @NonNull CharPosition end,
                       @NonNull CharSequence insertedContent) {
        rerun();
    }

    @Override
    public void delete(@NonNull CharPosition start, @NonNull CharPosition end,
                       @NonNull CharSequence deletedContent) {
        rerun();
    }

    @Override
    public void rerun() {
        if (content == null || receiver == null) {
            return;
        }
        Styles styles = new Styles();
        LineSpans lineSpans = new LineSpans(content.getLineCount());
        styles.spans = lineSpans;
        Spans.Modifier modifier = lineSpans.modify();
        diagnostics.reset();

        int lineCount = content.getLineCount();
        if (lineCount > 1 && content.getLine(lineCount - 1).length() == 0) {
            lineCount--;
        }
        StringBuilder source = new StringBuilder();
        int[] lineOffsets = new int[lineCount + 1];
        for (int line = 0; line < lineCount; line++) {
            lineOffsets[line] = source.length();
            source.append(content.getLine(line).toString());
            source.append('\n');
        }
        lineOffsets[lineCount] = source.length();

        analyze(source.toString(), lineOffsets, modifier, diagnostics);
        if (!diagnosticsEnabled()) {
            diagnostics.reset();
        }
        styles.finishBuilding();
        receiver.setStyles(this, styles);
        receiver.setDiagnostics(this, diagnostics);
    }

    protected abstract void analyze(@NonNull String source, @NonNull int[] lineOffsets,
                                    @NonNull Spans.Modifier modifier,
                                    @NonNull DiagnosticsContainer diagnostics);

    private boolean diagnosticsEnabled() {
        if (!IdePreferences.isInitialized()) {
            return true; // JVM unit tests run without SharedPreferences.
        }
        if (!IdePreferences.isDiagnosticsEnabled()) {
            return false;
        }
        return !(this instanceof JavaAnalyzeManager) || IdePreferences.isJavaDiagnosticsEnabled();
    }

    protected static void addSpan(Spans.Modifier modifier, int line, int column, long style) {
        List<Span> spans = new ArrayList<>(2);
        spans.add(Span.obtain(0, TextStyle.makeStyle(io.github.rosemoe.sora.widget.schemes
                .EditorColorScheme.TEXT_NORMAL)));
        if (column > 0) {
            spans.add(Span.obtain(column, style));
        }
        modifier.setSpansOnLine(line, spans);
    }

    protected static long style(int colorId, boolean bold, boolean italic) {
        // Background color id 0 means "no span background". Passing TEXT_NORMAL here
        // would paint the text color as a solid rectangle behind every styled token.
        return TextStyle.makeStyle(colorId, 0, bold, italic, false);
    }

    protected static void addProblem(DiagnosticsContainer container, int start, int end,
                                     short severity, String message) {
        DiagnosticRegion region = new DiagnosticRegion(start, end, severity, 0,
                new DiagnosticDetail(message, null, null, null));
        container.addDiagnostic(region);
    }

    @Override
    public void destroy() {
        receiver = null;
        content = null;
        diagnostics.reset();
    }

    /** Simple per-line Spans implementation used by our analyzers. */
    protected static final class LineSpans implements Spans {
        private final List<List<Span>> lines = new ArrayList<>();

        LineSpans(int lineCount) {
            for (int i = 0; i < lineCount; i++) {
                lines.add(new ArrayList<>());
            }
        }

        @Override
        public void adjustOnInsert(CharPosition start, CharPosition end) {
            while (lines.size() <= end.line) {
                lines.add(new ArrayList<>());
            }
        }

        @Override
        public void adjustOnDelete(CharPosition start, CharPosition end) {
            while (lines.size() > end.line - start.line + 1 && lines.size() > 1) {
                lines.remove(lines.size() - 1);
            }
        }

        @Override
        public Reader read() {
            return new Reader() {
                private int line = 0;

                @Override
                public void moveToLine(int line) {
                    this.line = line;
                }

                @Override
                public int getSpanCount() {
                    return getSpansOnLine(line).size();
                }

                @Override
                public Span getSpanAt(int index) {
                    return getSpansOnLine(line).get(index);
                }

                @Override
                public List<Span> getSpansOnLine(int targetLine) {
                    if (targetLine < 0 || targetLine >= lines.size()) {
                        return java.util.Collections.singletonList(
                                Span.obtain(0, TextStyle.makeStyle(
                                        io.github.rosemoe.sora.widget.schemes.EditorColorScheme
                                                .TEXT_NORMAL)));
                    }
                    return lines.get(targetLine);
                }
            };
        }

        @Override
        public boolean supportsModify() {
            return true;
        }

        @Override
        public Modifier modify() {
            return new Modifier() {
                @Override
                public void setSpansOnLine(int line, List<Span> spans) {
                    while (lines.size() <= line) {
                        lines.add(new ArrayList<>());
                    }
                    List<Span> copy = new ArrayList<>(spans.size());
                    for (Span span : spans) {
                        copy.add(Span.obtain(span.getColumn(), span.getStyle()));
                    }
                    lines.set(line, copy);
                }

                @Override
                public void addLineAt(int line, List<Span> spans) {
                    setSpansOnLine(line, spans);
                }

                @Override
                public void deleteLineAt(int line) {
                    if (line >= 0 && line < lines.size()) {
                        lines.remove(line);
                    }
                }
            };
        }

        @Override
        public int getLineCount() {
            return lines.size();
        }
    }
}
