package com.androidide.editor.language;

import androidx.annotation.NonNull;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion;
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticsContainer;
import io.github.rosemoe.sora.lang.styling.Span;
import io.github.rosemoe.sora.lang.styling.Spans;
import com.androidide.editor.scheme.SchemeAndroidIDE;

/** Java lexer/highlighter and structural bracket diagnostics. */
public final class JavaAnalyzeManager extends TokenAnalyzer {

    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
            "class", "const", "continue", "default", "do", "double", "else", "enum",
            "extends", "final", "finally", "float", "for", "goto", "if", "implements",
            "import", "instanceof", "int", "interface", "long", "native", "new",
            "package", "private", "protected", "public", "return", "short", "static",
            "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while", "true", "false", "null",
            "record", "sealed", "permits", "var", "yield"));

    private static final Set<String> PRIMITIVES = new HashSet<>(Arrays.asList(
            "boolean", "byte", "char", "short", "int", "long", "float", "double", "void"));

    @Override
    protected void analyze(@NonNull String source, @NonNull int[] lineOffsets,
                           @NonNull Spans.Modifier modifier,
                           @NonNull DiagnosticsContainer diagnostics) {
        int lineCount = lineOffsets.length - 1;
        long normal = style(SchemeAndroidIDE.PLAIN_TEXT, false, false);
        long keyword = style(SchemeAndroidIDE.KEYWORD, true, false);
        long type = style(SchemeAndroidIDE.TYPE, false, false);
        long string = style(SchemeAndroidIDE.STRING, false, false);
        long number = style(SchemeAndroidIDE.NUMBER, false, false);
        long comment = style(SchemeAndroidIDE.COMMENT, false, true);
        long annotation = style(SchemeAndroidIDE.ANNOTATION, false, false);
        long ident = style(SchemeAndroidIDE.IDENTIFIER, false, false);
        long operator = style(SchemeAndroidIDE.OPERATOR, false, false);

        Deque<Character> expected = new ArrayDeque<>();
        Deque<Integer> positions = new ArrayDeque<>();
        boolean inBlockComment = false;

        for (int line = 0; line < lineCount; line++) {
            int start = lineOffsets[line];
            int end = lineOffsets[line + 1] - 1; // exclude '\n'
            if (end > start && source.charAt(end - 1) == '\r') {
                end--;
            }
            int i = start;
            int spanColumn = 0;
            long currentStyle = normal;
            java.util.List<Span> spans = new java.util.ArrayList<>();

            while (i < end) {
                char c = source.charAt(i);
                if (inBlockComment) {
                    if (c == '*' && i + 1 < end && source.charAt(i + 1) == '/') {
                        inBlockComment = false;
                        i += 2;
                    } else {
                        i++;
                    }
                    continue;
                }
                if (c == '/' && i + 1 < end && source.charAt(i + 1) == '/') {
                    break;
                }
                if (c == '/' && i + 1 < end && source.charAt(i + 1) == '*') {
                    inBlockComment = true;
                    i += 2;
                    continue;
                }
                if (c == '"' || c == '\'') {
                    char quote = c;
                    int tokenStart = i;
                    i++;
                    while (i < end) {
                        char ch = source.charAt(i);
                        if (ch == '\\' && i + 1 < end) {
                            i += 2;
                            continue;
                        }
                        if (ch == quote) {
                            i++;
                            break;
                        }
                        i++;
                    }
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = tokenStart - start;
                    currentStyle = string;
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = i - start;
                    currentStyle = normal;
                    continue;
                }
                if (Character.isDigit(c)) {
                    int tokenStart = i;
                    i++;
                    while (i < end && (Character.isLetterOrDigit(source.charAt(i))
                            || source.charAt(i) == '.' || source.charAt(i) == '_')) {
                        i++;
                    }
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = tokenStart - start;
                    currentStyle = number;
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = i - start;
                    currentStyle = normal;
                    continue;
                }
                if (Character.isJavaIdentifierStart(c)) {
                    int tokenStart = i;
                    i++;
                    while (i < end && Character.isJavaIdentifierPart(source.charAt(i))) {
                        i++;
                    }
                    String word = source.substring(tokenStart, i);
                    long wordStyle = classify(word, source, i, end);
                    if (wordStyle != normal) {
                        pushSpan(spans, spanColumn, currentStyle);
                        spanColumn = tokenStart - start;
                        currentStyle = wordStyle;
                        pushSpan(spans, spanColumn, currentStyle);
                        spanColumn = i - start;
                        currentStyle = normal;
                    }
                    continue;
                }
                if (c == '@' && i + 1 < end && Character.isJavaIdentifierStart(source.charAt(i + 1))) {
                    int tokenStart = i;
                    i++;
                    while (i < end && Character.isJavaIdentifierPart(source.charAt(i))) {
                        i++;
                    }
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = tokenStart - start;
                    currentStyle = annotation;
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = i - start;
                    currentStyle = normal;
                    continue;
                }
                if (c == '{' || c == '(' || c == '[') {
                    expected.push(matchingClose(c));
                    positions.push(i);
                } else if (c == '}' || c == ')' || c == ']') {
                    if (!expected.isEmpty() && expected.peek() == c) {
                        expected.pop();
                        positions.pop();
                    } else {
                        addProblem(diagnostics, i, i + 1, DiagnosticRegion.SEVERITY_ERROR,
                                "Unmatched closing '" + c + "'");
                    }
                } else if ("+-*/%=<>!&|^~?:".indexOf(c) >= 0) {
                    int tokenStart = i;
                    i++;
                    while (i < end && "+-*/%=<>!&|^~?:".indexOf(source.charAt(i)) >= 0) {
                        i++;
                    }
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = tokenStart - start;
                    currentStyle = operator;
                    pushSpan(spans, spanColumn, currentStyle);
                    spanColumn = i - start;
                    currentStyle = normal;
                    continue;
                }
                i++;
            }
            if (inBlockComment) {
                pushSpan(spans, spanColumn, currentStyle);
                spanColumn = 0;
                currentStyle = comment;
                pushSpan(spans, spanColumn, currentStyle);
                spanColumn = end - start;
                currentStyle = normal;
            }
            // Color the rest of the line (including line comments).
            pushSpan(spans, spanColumn, currentStyle);
            if (inBlockComment && spanColumn < end - start) {
                spans.add(io.github.rosemoe.sora.lang.styling.Span.obtain(
                        end - start, style(SchemeAndroidIDE.COMMENT, false, true)));
            } else if (!inBlockComment) {
                int commentStart = source.indexOf("//", start);
                if (commentStart >= start && commentStart < end) {
                    spans.add(io.github.rosemoe.sora.lang.styling.Span.obtain(
                            commentStart - start, comment));
                }
            }
            if (spans.isEmpty()) {
                spans.add(io.github.rosemoe.sora.lang.styling.Span.obtain(0, normal));
            }
            modifier.setSpansOnLine(line, spans);
        }

        while (!expected.isEmpty()) {
            int pos = positions.pop();
            char close = expected.pop();
            addProblem(diagnostics, pos, Math.min(pos + 1, source.length()),
                    DiagnosticRegion.SEVERITY_ERROR, "Missing closing '" + close + "'");
        }
    }

    private static long classify(String word, String source, int after, int end) {
        if (KEYWORDS.contains(word)) {
            return PRIMITIVES.contains(word)
                    ? style(SchemeAndroidIDE.TYPE, true, false)
                    : style(SchemeAndroidIDE.KEYWORD, true, false);
        }
        int next = after;
        while (next < end && Character.isWhitespace(source.charAt(next))) {
            next++;
        }
        if (next < end && source.charAt(next) == '(') {
            return style(SchemeAndroidIDE.IDENTIFIER, false, false);
        }
        if (Character.isUpperCase(word.charAt(0))) {
            return style(SchemeAndroidIDE.TYPE, false, false);
        }
        return style(SchemeAndroidIDE.PLAIN_TEXT, false, false);
    }

    private static void pushSpan(java.util.List<io.github.rosemoe.sora.lang.styling.Span> spans,
                                 int column, long style) {
        spans.add(io.github.rosemoe.sora.lang.styling.Span.obtain(column, style));
    }

    private static char matchingClose(char open) {
        switch (open) {
            case '{': return '}';
            case '(': return ')';
            case '[': return ']';
            default: return open;
        }
    }
}
