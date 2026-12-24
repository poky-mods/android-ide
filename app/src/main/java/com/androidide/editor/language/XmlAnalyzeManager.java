package com.androidide.editor.language;

import androidx.annotation.NonNull;

import java.util.ArrayDeque;
import java.util.Deque;

import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticsContainer;
import io.github.rosemoe.sora.lang.styling.Span;
import io.github.rosemoe.sora.lang.styling.Spans;
import com.androidide.editor.scheme.SchemeAndroidIDE;

/** XML / Android resource lexer with tag-balance diagnostics. */
public final class XmlAnalyzeManager extends TokenAnalyzer {

    @Override
    protected void analyze(@NonNull String source, @NonNull int[] lineOffsets,
                           @NonNull Spans.Modifier modifier,
                           @NonNull DiagnosticsContainer diagnostics) {
        int lineCount = lineOffsets.length - 1;
        long normal = style(SchemeAndroidIDE.PLAIN_TEXT, false, false);
        long tagName = style(SchemeAndroidIDE.TAG_NAME, true, false);
        long attrName = style(SchemeAndroidIDE.ATTRIBUTE_NAME, false, false);
        long attrValue = style(SchemeAndroidIDE.ATTRIBUTE_VALUE, false, false);
        long decl = style(SchemeAndroidIDE.XML_DECL, false, true);
        long comment = style(SchemeAndroidIDE.COMMENT, false, true);

        Deque<String> openTags = new ArrayDeque<>();
        boolean inComment = false;

        for (int line = 0; line < lineCount; line++) {
            int start = lineOffsets[line];
            int end = lineOffsets[line + 1] - 1;
            if (end > start && source.charAt(end - 1) == '\r') {
                end--;
            }
            java.util.List<Span> spans = new java.util.ArrayList<>();
            int i = start;
            int spanColumn = 0;
            long currentStyle = normal;

            while (i < end) {
                if (inComment) {
                    if (source.startsWith("-->", i)) {
                        inComment = false;
                        i += 3;
                    } else {
                        i++;
                    }
                    continue;
                }
                if (source.startsWith("<!--", i)) {
                    inComment = true;
                    push(spans, spanColumn, currentStyle);
                    spanColumn = i - start;
                    currentStyle = comment;
                    push(spans, spanColumn, currentStyle);
                    spanColumn = end - start;
                    currentStyle = normal;
                    i += 4;
                    continue;
                }
                if (source.charAt(i) != '<') {
                    i++;
                    continue;
                }
                int tagStart = i;
                boolean closing = i + 1 < end && source.charAt(i + 1) == '/';
                boolean processing = i + 1 < end
                        && (source.charAt(i + 1) == '?' || source.charAt(i + 1) == '!');
                i += closing || processing ? 2 : 1;
                int nameStart = i;
                while (i < end && (Character.isLetterOrDigit(source.charAt(i))
                        || source.charAt(i) == ':' || source.charAt(i) == '_'
                        || source.charAt(i) == '-' || source.charAt(i) == '.')) {
                    i++;
                }
                String tagNameText = source.substring(nameStart, i);

                push(spans, spanColumn, currentStyle);
                spanColumn = tagStart - start;
                currentStyle = processing ? decl : tagName;
                push(spans, spanColumn, currentStyle);
                spanColumn = i - start;
                currentStyle = normal;

                boolean selfClosing = false;
                while (i < end) {
                    char c = source.charAt(i);
                    if (c == '>') {
                        i++;
                        break;
                    }
                    if (c == '/' && i + 1 < end && source.charAt(i + 1) == '>') {
                        selfClosing = true;
                        i += 2;
                        break;
                    }
                    if (c == '"' || c == '\'') {
                        int valueStart = i;
                        char quote = c;
                        i++;
                        while (i < end && source.charAt(i) != quote) {
                            i++;
                        }
                        if (i < end) {
                            i++;
                        }
                        push(spans, spanColumn, currentStyle);
                        spanColumn = valueStart - start;
                        currentStyle = attrValue;
                        push(spans, spanColumn, currentStyle);
                        spanColumn = i - start;
                        currentStyle = normal;
                        continue;
                    }
                    if (Character.isLetter(c) || c == ':' || c == '_' || c == '-' || c == '.') {
                        int attrStart = i;
                        while (i < end && (Character.isLetterOrDigit(source.charAt(i))
                                || source.charAt(i) == ':' || source.charAt(i) == '_'
                                || source.charAt(i) == '-' || source.charAt(i) == '.')) {
                            i++;
                        }
                        push(spans, spanColumn, currentStyle);
                        spanColumn = attrStart - start;
                        currentStyle = attrName;
                        push(spans, spanColumn, currentStyle);
                        spanColumn = i - start;
                        currentStyle = normal;
                        continue;
                    }
                    i++;
                }

                if (!processing && !selfClosing) {
                    if (closing) {
                        if (!openTags.isEmpty() && openTags.peek().equals(tagNameText)) {
                            openTags.pop();
                        } else {
                            addProblem(diagnostics, tagStart, i, DiagnosticRegion.SEVERITY_ERROR,
                                    "Unexpected closing tag </" + tagNameText + ">");
                        }
                    } else {
                        openTags.push(tagNameText);
                    }
                }
            }
            push(spans, spanColumn, currentStyle);
            if (spans.isEmpty()) {
                spans.add(Span.obtain(0, normal));
            }
            modifier.setSpansOnLine(line, spans);
        }

        while (!openTags.isEmpty()) {
            String tag = openTags.pop();
            addProblem(diagnostics, 0, Math.min(1, source.length()),
                    DiagnosticRegion.SEVERITY_WARNING, "Unclosed XML tag <" + tag + ">");
        }
    }

    private static void push(java.util.List<Span> spans, int column, long style) {
        spans.add(Span.obtain(column, style));
    }
}
