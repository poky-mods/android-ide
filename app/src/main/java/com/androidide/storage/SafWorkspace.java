package com.androidide.storage;

import android.content.Context;
import android.net.Uri;

import com.androidide.core.ProjectInfo;

import java.io.IOException;
import java.util.List;

/** Workspace backed by a user-selected SAF document tree. */
public final class SafWorkspace implements WorkspaceManager {

    private final Context context;
    private final Uri treeUri;
    private final SafFile root;

    public SafWorkspace(Context context, Uri treeUri) throws IOException {
        this.context = context.getApplicationContext();
        this.treeUri = treeUri;
        this.root = SafFile.fromTreeUri(this.context, treeUri);
    }

    public Uri getTreeUri() {
        return treeUri;
    }

    @Override
    public String getDisplayName() {
        return root.getName();
    }

    @Override
    public String getLocation() {
        return "SAF · " + root.getName();
    }

    @Override
    public boolean isSaf() {
        return true;
    }

    @Override
    public VirtualFile getRoot() {
        return root;
    }

    @Override
    public List<ProjectInfo> listProjects() throws IOException {
        return ProjectScanner.scanWorkspace(root);
    }

    @Override
    public VirtualFile findProject(String name) {
        return root.findChildOrNull(name);
    }

    @Override
    public VirtualFile createProjectDirectory(String name) throws IOException {
        return root.createChild(name, true);
    }

    @Override
    public boolean deleteProject(String name) throws IOException {
        VirtualFile project = findProject(name);
        if (project == null || !project.isDirectory()) return false;
        return project.delete();
    }

    @Override
    public boolean renameProject(String oldName, String newName) throws IOException {
        VirtualFile project = findProject(oldName);
        if (project == null || !project.isDirectory()) return false;
        return project.renameTo(newName);
    }

    @Override
    public VirtualFile importProject(VirtualFile sourceDirectory, String targetName)
            throws IOException {
        return VirtualFiles.copyTree(sourceDirectory, root, targetName);
    }
}
