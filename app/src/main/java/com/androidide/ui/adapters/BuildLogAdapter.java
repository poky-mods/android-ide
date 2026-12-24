package com.androidide.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.util.BuildLog;

import java.util.ArrayList;
import java.util.List;

/** Build output / diagnostics list in the editor bottom sheet. */
public final class BuildLogAdapter extends RecyclerView.Adapter<BuildLogAdapter.ViewHolder> {

    private final List<BuildLog.Entry> entries = new ArrayList<>();

    public void setEntries(List<BuildLog.Entry> items) {
        entries.clear();
        entries.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_build_log, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BuildLog.Entry entry = entries.get(position);
        String prefix = entry.level == BuildLog.Level.ERROR ? "e: "
                : entry.level == BuildLog.Level.WARNING ? "w: "
                : entry.level == BuildLog.Level.SUCCESS ? "✓ " : "";
        String text = prefix + entry.message;
        if (entry.hasLocation()) {
            text += " (" + entry.file + ":" + entry.line + ")";
        }
        holder.message.setText(text);
        int color = entry.level == BuildLog.Level.ERROR ? R.color.diagnostic_error
                : entry.level == BuildLog.Level.WARNING ? R.color.diagnostic_warning
                : entry.level == BuildLog.Level.SUCCESS ? R.color.diagnostic_success
                : R.color.text_primary;
        holder.message.setTextColor(holder.itemView.getContext().getColor(color));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView message;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            message = itemView.findViewById(R.id.log_message);
        }
    }
}
