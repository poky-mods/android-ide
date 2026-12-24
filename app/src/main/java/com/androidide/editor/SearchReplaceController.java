package com.androidide.editor;

import com.androidide.util.FileIO;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** In-file and project-wide search/replace operations. */
public final class SearchReplaceController {

    public static final class Match {
        public final File file;
        public final int line;
        public final int startColumn;
        public final int endColumn;
        public final String lineText;

        public Match(File file, int line, int startColumn, int endColumn, String lineText) {
            this.file = file;
            this.line = line;
            this.startColumn = startColumn;
            this.endColumn = endColumn;
            this.lineText = lineText;
        }
    }

    private SearchReplaceController() {
    }

    public static List<Match> searchInText(String text, String query, boolean caseSensitive,
                                           boolean wholeWord, File file) {
        List<Match> matches = new ArrayList<>();
        if (query.isEmpty()) {
            return matches;
        }
        String needle = caseSensitive ? query : query.toLowerCase(Locale.US);
        String[] lines = text.split("\\R", -1);
        for (int line = 0; line < lines.length; line++) {
            String original = lines[line];
            String haystack = caseSensitive ? original : original.toLowerCase(Locale.US);
            int from = 0;
            int idx;
            while ((idx = haystack.indexOf(needle, from)) >= 0) {
                int end = idx + needle.length();
                if (wholeWord && !isWordBoundary(original, idx) && !isWordBoundary(original, end)) {
                    from = end;
                    continue;
                }
                matches.add(new Match(file, line, idx, end, original));
                from = end;
            }
        }
        return matches;
    }

    public static List<Match> searchInProject(File root, List<File> files, String query,
                                              boolean caseSensitive, boolean wholeWord) {
        List<Match> all = new ArrayList<>();
        for (File file : files) {
            if (!FileIO.isTextFile(file) || file.length() > 2 * 1024 * 1024) {
                continue;
            }
            try {
                all.addAll(searchInText(FileIO.read(file), query, caseSensitive, wholeWord, file));
            } catch (IOException ignored) {
                // Skip unreadable files.
            }
        }
        return all;
    }

    public static int replaceInText(String text, String query, String replacement,
                                    boolean caseSensitive, boolean wholeWord,
                                    StringBuilder out) {
        List<Match> matches = searchInText(text, query, caseSensitive, wholeWord, null);
        if (matches.isEmpty()) {
            out.append(text);
            return 0;
        }
        String[] lines = text.split("\\R", -1);
        int matchIndex = 0;
        for (int line = 0; line < lines.length; line++) {
            String original = lines[line];
            int cursor = 0;
            while (matchIndex < matches.size() && matches.get(matchIndex).line == line) {
                Match match = matches.get(matchIndex++);
                out.append(original, cursor, match.startColumn).append(replacement);
                cursor = match.endColumn;
            }
            out.append(original, cursor, original.length());
            if (line < lines.length - 1) {
                out.append('\n');
            }
        }
        return matches.size();
    }

    public static int replaceInFiles(List<File> files, String query, String replacement,
                                     boolean caseSensitive, boolean wholeWord) throws IOException {
        int total = 0;
        for (File file : files) {
            if (!FileIO.isTextFile(file) || file.length() > 2 * 1024 * 1024) {
                continue;
            }
            String content = FileIO.read(file);
            StringBuilder out = new StringBuilder();
            int count = replaceInText(content, query, replacement, caseSensitive, wholeWord, out);
            if (count > 0) {
                FileIO.write(file, out.toString());
                total += count;
            }
        }
        return total;
    }

    private static boolean isWordBoundary(String text, int index) {
        if (index < 0 || index >= text.length()) {
            return true;
        }
        return !Character.isLetterOrDigit(text.charAt(index)) && text.charAt(index) != '_';
    }
}
