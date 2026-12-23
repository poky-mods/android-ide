package com.androidide.templates;

import com.androidide.storage.VirtualFile;
import com.androidide.storage.WorkspaceManager;

import java.io.IOException;

/** Coordinates template lookup and generation into the active workspace. */
public final class TemplateGenerator {

    private TemplateGenerator() {}

    public static VirtualFile create(WorkspaceManager workspace, ProjectSpec spec,
                                     String templateId) throws IOException {
        VirtualFile projectDir = workspace.createProjectDirectory(spec.getName());
        try {
            TemplateRegistry.get(templateId).generate(projectDir, spec);
            return projectDir;
        } catch (IOException | RuntimeException e) {
            try {
                projectDir.delete();
            } catch (IOException ignored) {
                // Preserve the original generation error.
            }
            throw e;
        }
    }
}
