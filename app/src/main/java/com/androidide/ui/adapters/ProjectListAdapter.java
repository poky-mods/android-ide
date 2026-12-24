package com.androidide.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.core.ProjectInfo;
import com.androidide.project.GradleConfigParser;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Recent projects list on the welcome screen. */
public final class ProjectListAdapter
        extends RecyclerView.Adapter<ProjectListAdapter.ViewHolder> {

    public interface OnProjectSelected {
        void onSelected(File projectDir);
    }

    private final List<File> projects = new ArrayList<>();
    private final OnProjectSelected listener;

    public ProjectListAdapter(OnProjectSelected listener) {
        this.listener = listener;
    }

    public void setProjects(List<File> files) {
        projects.clear();
        projects.addAll(files);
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
        File dir = projects.get(position);
        holder.name.setText(dir.getName());
        try {
            ProjectInfo info = GradleConfigParser.parse(dir);
            holder.details.setText(info.getEffectiveApplicationId() + " · compileSdk "
                    + info.compileSdk);
        } catch (IOException e) {
            holder.details.setText(dir.getAbsolutePath());
        }
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSelected(dir);
            }
        });
    }

    @Override
    public int getItemCount() {
        return projects.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView details;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.project_name);
            details = itemView.findViewById(R.id.project_details);
        }
    }
}
