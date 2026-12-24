package com.androidide.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Build output and diagnostic model shared by the build panel and editor. */
public final class BuildLog {

    public enum Level {
        INFO, WARNING, ERROR, SUCCESS
    }

    public static final class Entry {
        public final Level level;
        public final String message;
        public final String file;
        public final int line;
        public final int column;
        public final long timestamp = System.currentTimeMillis();

        public Entry(Level level, String message, String file, int line, int column) {
            this.level = level;
            this.message = message;
            this.file = file;
            this.line = line;
            this.column = column;
        }

        public boolean hasLocation() {
            return file != null && !file.isEmpty() && line > 0;
        }
    }

    private final List<Entry> entries = Collections.synchronizedList(new ArrayList<>());
    private final StringBuilder plainText = new StringBuilder();

    public void info(String message) {
        append(Level.INFO, message, null, 0, 0);
    }

    public void warning(String message) {
        append(Level.WARNING, message, null, 0, 0);
    }

    public void error(String message) {
        append(Level.ERROR, message, null, 0, 0);
    }

    public void error(String message, String file, int line, int column) {
        append(Level.ERROR, message, file, line, column);
    }

    public void success(String message) {
        append(Level.SUCCESS, message, null, 0, 0);
    }

    public void append(Level level, String message, String file, int line, int column) {
        Entry entry = new Entry(level, message, file, line, column);
        entries.add(entry);
        String prefix = level == Level.ERROR ? "e: "
                : level == Level.WARNING ? "w: "
                : level == Level.SUCCESS ? "✓ " : "";
        plainText.append(prefix).append(message);
        if (entry.hasLocation()) {
            plainText.append(" (").append(file).append(':').append(line).append(')');
        }
        plainText.append('\n');
    }

    public List<Entry> getEntries() {
        synchronized (entries) {
            return new ArrayList<>(entries);
        }
    }

    public List<Entry> getDiagnostics() {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : getEntries()) {
            if (entry.level == Level.ERROR || entry.level == Level.WARNING) {
                result.add(entry);
            }
        }
        return result;
    }

    public String getPlainText() {
        synchronized (entries) {
            return plainText.toString();
        }
    }

    public void clear() {
        synchronized (entries) {
            entries.clear();
            plainText.setLength(0);
        }
    }

    public boolean hasErrors() {
        for (Entry entry : getEntries()) {
            if (entry.level == Level.ERROR) {
                return true;
            }
        }
        return false;
    }
}
