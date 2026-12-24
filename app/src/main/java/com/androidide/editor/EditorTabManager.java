package com.androidide.editor;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ordered tabs and active document state for the editor. */
public final class EditorTabManager {

    public interface Listener {
        void onTabsChanged();
        void onSelectionChanged(EditorDocument document);
    }

    private final List<EditorDocument> tabs = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();
    private EditorDocument active;

    public EditorDocument open(EditorDocument document) {
        for (EditorDocument tab : tabs) {
            if (tab.getFile().equals(document.getFile())) {
                select(tab);
                return tab;
            }
        }
        tabs.add(document);
        select(document);
        notifyTabs();
        return document;
    }

    public void select(EditorDocument document) {
        if (active == document) {
            return;
        }
        active = document;
        for (Listener listener : new ArrayList<>(listeners)) {
            listener.onSelectionChanged(document);
        }
    }

    public void close(EditorDocument document) {
        int index = tabs.indexOf(document);
        if (index < 0) {
            return;
        }
        tabs.remove(index);
        if (active == document) {
            EditorDocument next = tabs.isEmpty() ? null
                    : tabs.get(Math.min(index, tabs.size() - 1));
            active = next;
            for (Listener listener : new ArrayList<>(listeners)) {
                listener.onSelectionChanged(next);
            }
        }
        notifyTabs();
    }

    public void closeAll() {
        tabs.clear();
        active = null;
        for (Listener listener : new ArrayList<>(listeners)) {
            listener.onSelectionChanged(null);
        }
        notifyTabs();
    }

    public List<EditorDocument> getTabs() {
        return Collections.unmodifiableList(new ArrayList<>(tabs));
    }

    public EditorDocument getActive() {
        return active;
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void notifyTabs() {
        for (Listener listener : new ArrayList<>(listeners)) {
            listener.onTabsChanged();
        }
    }
}
