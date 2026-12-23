package com.androidide.storage;

import com.androidide.core.ProjectInfo;

import java.io.IOException;
import java.util.List;

/**
 * Abstraction over the active workspace directory (filesystem or SAF).
 */
public interface WorkspaceManager {

    String getDisplayName();

    String getLocation();

    boolean isSaf();

    VirtualFile getRoot();

    List<ProjectInfo> listProjects() throws IOException;

    VirtualFile findProject(String name);

    VirtualFile createProjectDirectory(String name) throws IOException;

    boolean deleteProject(String name) throws IOException;

    boolean renameProject(String oldName, String newName) throws IOException;

    /** Copies an external project directory into this workspace. */
    VirtualFile importProject(VirtualFile sourceDirectory, String targetName) throws IOException;
}
