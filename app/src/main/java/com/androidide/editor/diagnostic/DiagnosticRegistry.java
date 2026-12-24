package com.androidide.editor.diagnostic;

import com.androidide.util.BuildLog;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Maps build/editor diagnostics to files for the diagnostics panel. */
public final class DiagnosticRegistry {

    public static final class Item {
        public final File file;
        public final int line;
        public final int column;
        public final BuildLog.Level level;
        public final String message;

        public Item(File file, int line, int column, BuildLog.Level level, String message) {
            this.file = file;
            this.line = line;
            this.column = column;
            this.level = level;
            this.message = message;
        }
    }

    private final List<Item> items = Collections.synchronizedList(new ArrayList<>());
    private final List<Runnable> listeners = Collections.synchronizedList(new ArrayList<>());

    public void clear() {
        items.clear();
        notifyListeners();
    }

    public void add(File file, int line, int column, BuildLog.Level level, String message) {
        items.add(new Item(file, line, column, level, message));
        notifyListeners();
    }

    public void addAll(BuildLog log, File projectRoot) {
        for (BuildLog.Entry entry : log.getDiagnostics()) {
            File file = entry.hasLocation()
                    ? resolve(projectRoot, entry.file) : null;
            add(file, entry.line, entry.column, entry.level, entry.message);
        }
    }

    public List<Item> getItems() {
        synchronized (items) {
            return new ArrayList<>(items);
        }
    }

    public List<Item> getItemsFor(File file) {
        List<Item> result = new ArrayList<>();
        for (Item item : getItems()) {
            if (item.file != null && item.file.equals(file)) {
                result.add(item);
            }
        }
        return result;
    }

    public int getErrorCount() {
        int count = 0;
        for (Item item : getItems()) {
            if (item.level == BuildLog.Level.ERROR) {
                count++;
            }
        }
        return count;
    }

    public int getWarningCount() {
        int count = 0;
        for (Item item : getItems()) {
            if (item.level == BuildLog.Level.WARNING) {
                count++;
            }
        }
        return count;
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        synchronized (listeners) {
            for (Runnable listener : new ArrayList<>(listeners)) {
                listener.run();
            }
        }
    }

    private static File resolve(File root, String path) {
        File f = new File(path);
        return f.isAbsolute() ? f : new File(root, path);
    }
}
