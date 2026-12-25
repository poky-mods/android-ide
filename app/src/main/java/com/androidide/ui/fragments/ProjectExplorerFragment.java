package com.androidide.ui.fragments;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.androidide.R;
import com.androidide.core.IdeApplication;
import com.androidide.ui.adapters.FileTreeAdapter;

import java.io.File;

/** Project file tree shown in the editor's start drawer. */
public final class ProjectExplorerFragment extends Fragment {

    public interface OnFileSelected {
        void onFileSelected(File file);
    }

    private FileTreeAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_project_explorer, container, false);
        RecyclerView list = view.findViewById(R.id.explorer_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new FileTreeAdapter(file -> {
            Activity host = getActivity();
            if (host instanceof OnFileSelected) {
                ((OnFileSelected) host).onFileSelected(file);
            }
        });
        list.setAdapter(adapter);
        refresh();
        return view;
    }

    public void refresh() {
        if (adapter != null) {
            adapter.setRoot(IdeApplication.getWorkspace().getRootDir());
        }
    }

    public void filter(String query) {
        if (adapter != null) {
            adapter.filter(query);
        }
    }
}
