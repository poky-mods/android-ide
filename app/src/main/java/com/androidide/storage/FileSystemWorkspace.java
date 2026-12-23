package com.androidide.storage;

import com.androidide.core.ProjectInfo;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Workspace backed by a regular filesystem directory (default or custom path). */
public final class FileSystemWorkspace implements WorkspaceManager {

    private final File rootDir;
    private final DiskFile root;

    public FileSystemWorkspace(String path) throws IOException {
        this.rootDir = new File(path).getAbsoluteFile();
        if (!rootDir.exists() && !rootDir.mkdirs()) {
            throw new IOException("Cannot create workspace directory: " + rootDir);
        }
        if (!rootDir.isDirectory() || !rootDir.canWrite()) {
            throw new IOException("Workspace directory is not writable: " + rootDir);
        }
        this.root = new DiskFile(rootDir);
    }

    @Override
    public String getDisplayName() {
        return rootDir.getAbsolutePath();
    }

    @Override
    public String getLocation() {
        return rootDir.getAbsolutePath();
    }

    @Override
    public boolean isSaf() {
        return false;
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
