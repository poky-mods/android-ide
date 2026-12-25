package com.androidide.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Flat, indented file explorer for the editor's start drawer. */
public final class FileTreeAdapter extends RecyclerView.Adapter<FileTreeAdapter.ViewHolder> {

    public interface OnFileClickListener {
        void onFileClicked(File file);
    }

    private final List<Entry> entries = new ArrayList<>();
    private final OnFileClickListener listener;
    private final java.util.Set<String> collapsed = new java.util.HashSet<>();
    private File root;
    private String query = "";

    public FileTreeAdapter(OnFileClickListener listener) {
        this.listener = listener;
    }

    public void setRoot(File root) {
        this.root = root;
        this.collapsed.clear();
        rebuild();
    }

    /** Filters visible files by name (case-insensitive); clears with an empty query. */
    public void filter(String query) {
        this.query = query == null ? "" : query.trim().toLowerCase(java.util.Locale.US);
        rebuild();
    }

    private void rebuild() {
        entries.clear();
        if (root != null) {
            if (query.isEmpty()) {
                build(root, 0);
            } else {
                buildFiltered(root, 0, new ArrayList<>());
            }
        }
        notifyDataSetChanged();
    }

    private void buildFiltered(File dir, int depth, List<String> ancestors) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        Arrays.sort(children, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) {
                return a.isDirectory() ? -1 : 1;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        for (File child : children) {
            String name = child.getName();
            if (name.equals(".git") || name.equals(".gradle") || name.equals("build")
                    || name.startsWith(".")) {
                continue;
            }
            if (child.isDirectory()) {
                ancestors.add(name.toLowerCase(java.util.Locale.US));
                buildFiltered(child, depth + 1, ancestors);
                ancestors.remove(ancestors.size() - 1);
            } else if (name.toLowerCase(java.util.Locale.US).contains(query)
                    || containsAny(ancestors, query)) {
                entries.add(new Entry(child, depth, false));
            }
        }
    }

    private static boolean containsAny(List<String> values, String query) {
        for (String value : values) {
            if (value.contains(query)) {
                return true;
            }
        }
        return false;
    }

    public void toggle(File dir) {
        String path = dir.getAbsolutePath();
        if (collapsed.contains(path)) {
            collapsed.remove(path);
        } else {
            collapsed.add(path);
        }
        rebuild();
    }

    private void build(File dir, int depth) {
        entries.add(new Entry(dir, depth, true));
        if (collapsed.contains(dir.getAbsolutePath())) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        Arrays.sort(children, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) {
                return a.isDirectory() ? -1 : 1;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        for (File child : children) {
            String name = child.getName();
            if (name.equals(".git") || name.equals(".gradle") || name.equals("build")
                    || name.startsWith(".")) {
                continue;
            }
            if (child.isDirectory()) {
                build(child, depth + 1);
            } else {
                entries.add(new Entry(child, depth + 1, false));
            }
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file_tree, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Entry entry = entries.get(position);
        holder.name.setText(entry.file.getName());
        holder.itemView.setPadding(12 + entry.depth * 18, 8, 12, 8);
        if (entry.directory) {
            holder.icon.setImageResource(collapsed.contains(entry.file.getAbsolutePath())
                    ? R.drawable.ic_folder_closed : R.drawable.ic_folder_open);
        } else {
            String n = entry.file.getName().toLowerCase(java.util.Locale.US);
            holder.icon.setImageResource(n.endsWith(".java") ? R.drawable.ic_file_java
                    : n.endsWith(".xml") ? R.drawable.ic_file_xml
                    : R.drawable.ic_file_generic);
        }
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                if (entry.directory) {
                    toggle(entry.file);
                } else {
                    listener.onFileClicked(entry.file);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    private static final class Entry {
        final File file;
        final int depth;
        final boolean directory;

        Entry(File file, int depth, boolean directory) {
            this.file = file;
            this.depth = depth;
            this.directory = directory;
        }
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.file_icon);
            name = itemView.findViewById(R.id.file_name);
        }
    }
}
