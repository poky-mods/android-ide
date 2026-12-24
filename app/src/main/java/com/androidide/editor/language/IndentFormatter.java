package com.androidide.editor.language;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.rosemoe.sora.lang.format.Formatter;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.text.TextRange;

/** Brace-aware indentation formatter for Java and XML source. */
public final class IndentFormatter implements Formatter {

    private final int tabSize;
    private final boolean xml;
    private FormatResultReceiver receiver;
    private volatile boolean running;

    public IndentFormatter(int tabSize, boolean xml) {
        this.tabSize = tabSize;
        this.xml = xml;
    }

    @Override
    public void format(@NonNull Content text, @NonNull TextRange cursorRange) {
        formatRegion(text, new TextRange(
                new io.github.rosemoe.sora.text.CharPosition(0, 0),
                new io.github.rosemoe.sora.text.CharPosition(
                        text.getLineCount() - 1,
                        text.getColumnCount(text.getLineCount() - 1))), cursorRange);
    }

    @Override
    public void formatRegion(@NonNull Content text, @NonNull TextRange rangeToFormat,
                             @NonNull TextRange cursorRange) {
        running = true;
        try {
            String[] lines = new String[text.getLineCount()];
            for (int i = 0; i < lines.length; i++) {
                lines[i] = text.getLine(i).toString();
            }
            int depth = 0;
            int start = Math.max(0, rangeToFormat.getStart().line);
            int end = Math.min(lines.length - 1, rangeToFormat.getEnd().line);
            for (int i = start; i <= end; i++) {
                String trimmed = lines[i].trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (!xml && (trimmed.startsWith("}") || trimmed.startsWith(")"))) {
                    depth = Math.max(0, depth - 1);
                } else if (xml && (trimmed.startsWith("</") || trimmed.startsWith("/>"))) {
                    depth = Math.max(0, depth - 1);
                }
                int desired = depth * tabSize;
                int existing = leadingSpaces(lines[i]);
                if (desired != existing) {
                    lines[i] = repeat(' ', desired) + trimmed;
                }
                if (opensBlock(trimmed)) {
                    depth++;
                }
            }
            ContentReference reference = new ContentReference(text);
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < lines.length; i++) {
                formatted.append(lines[i]);
                if (i < lines.length - 1) {
                    formatted.append(reference.getLineSeparator(i));
                }
            }
            if (receiver != null) {
                receiver.onFormatSucceed(formatted.toString(), cursorRange);
            }
        } catch (Throwable t) {
            if (receiver != null) {
                receiver.onFormatFail(t);
            }
        } finally {
            running = false;
        }
    }

    private boolean opensBlock(String trimmed) {
        if (xml) {
            return trimmed.startsWith("<") && !trimmed.startsWith("</")
                    && !trimmed.startsWith("<?") && !trimmed.startsWith("<!")
                    && !trimmed.endsWith("/>") && !trimmed.contains("</");
        }
        int opens = count(trimmed, '{');
        int closes = count(trimmed, '}');
        return opens > closes;
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }

    private static int leadingSpaces(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static String repeat(char c, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    @Override
    public void setReceiver(@Nullable FormatResultReceiver receiver) {
        this.receiver = receiver;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void destroy() {
        receiver = null;
    }
}
