package com.androidide.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.editor.EditorDocument;
import com.androidide.editor.EditorTabManager;

import java.util.ArrayList;
import java.util.List;

/** Horizontal strip of open editor tabs. */
public final class EditorTabsAdapter
        extends RecyclerView.Adapter<EditorTabsAdapter.ViewHolder> {

    public interface OnTabAction {
        void onSelect(EditorDocument document);
        void onClose(EditorDocument document);
    }

    private final EditorTabManager tabManager;
    private final OnTabAction action;
    private final List<EditorDocument> tabs = new ArrayList<>();

    public EditorTabsAdapter(EditorTabManager tabManager, OnTabAction action) {
        this.tabManager = tabManager;
        this.action = action;
        refresh();
    }

    public void refresh() {
        tabs.clear();
        tabs.addAll(tabManager.getTabs());
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_editor_tab, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EditorDocument doc = tabs.get(position);
        boolean active = tabManager.getActive() == doc;
        holder.label.setText((doc.isModified() ? "• " : "") + doc.getName());
        holder.itemView.setBackgroundColor(active
                ? holder.itemView.getContext().getColor(R.color.tab_active)
                : holder.itemView.getContext().getColor(R.color.tab_inactive));
        holder.itemView.setOnClickListener(v -> {
            if (action != null) {
                action.onSelect(doc);
            }
        });
        holder.close.setOnClickListener(v -> {
            if (action != null) {
                action.onClose(doc);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tabs.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView label;
        final View close;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            label = itemView.findViewById(R.id.tab_label);
            close = itemView.findViewById(R.id.tab_close);
        }
    }
}
