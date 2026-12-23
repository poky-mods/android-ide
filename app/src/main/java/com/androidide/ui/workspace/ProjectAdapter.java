package com.androidide.ui.workspace;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.core.ProjectInfo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Compact project cards shown on the Workspace screen. */
final class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.ViewHolder> {

    interface Listener {
        void onOpen(ProjectInfo project);
        void onMenu(ProjectInfo project, View anchor);
    }

    private final Listener listener;
    private final List<ProjectInfo> projects = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());

    ProjectAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<ProjectInfo> items) {
        projects.clear();
        projects.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_project, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ProjectInfo project = projects.get(position);
        holder.name.setText(project.getName());
        holder.summary.setText(project.getSummary());
        String date = project.getLastModified() > 0
                ? dateFormat.format(new Date(project.getLastModified())) : "";
        holder.meta.setText(date);
        holder.itemView.setOnClickListener(v -> listener.onOpen(project));
        holder.menuButton.setOnClickListener(v -> listener.onMenu(project, v));
    }

    @Override
    public int getItemCount() {
        return projects.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView summary;
        final TextView meta;
        final ImageButton menuButton;

        ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.projectName);
            summary = itemView.findViewById(R.id.projectSummary);
            meta = itemView.findViewById(R.id.projectMeta);
            menuButton = itemView.findViewById(R.id.projectMenuButton);
        }
    }
}
