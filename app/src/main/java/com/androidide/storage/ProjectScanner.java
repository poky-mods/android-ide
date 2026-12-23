package com.androidide.storage;

import com.androidide.core.ProjectInfo;
import com.androidide.gradle.GradleConfig;
import com.androidide.gradle.GradleConfigReader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Detects Android project directories and reads their Gradle configuration statically. */
public final class ProjectScanner {

    private ProjectScanner() {}

    public static boolean isAndroidProject(VirtualFile dir) {
        if (dir == null || !dir.isDirectory()) return false;
        VirtualFile app = dir.findChildOrNull("app");
        if (app != null && app.isDirectory()) {
            VirtualFile src = app.findChildOrNull("src");
            VirtualFile main = src != null ? src.findChildOrNull("main") : null;
            VirtualFile manifest = main != null ? main.findChildOrNull("AndroidManifest.xml") : null;
            if (manifest != null || app.findChildOrNull("build.gradle.kts") != null
                    || app.findChildOrNull("build.gradle") != null) {
                return true;
            }
        }
        return dir.findChildOrNull("AndroidManifest.xml") != null
                && (dir.findChildOrNull("build.gradle.kts") != null
                || dir.findChildOrNull("build.gradle") != null);
    }

    public static ProjectInfo scan(VirtualFile dir) {
        GradleConfig config = GradleConfigReader.read(dir);
        return new ProjectInfo(dir.getName(), dir, config);
    }

    public static List<ProjectInfo> scanWorkspace(VirtualFile root) throws IOException {
        List<ProjectInfo> projects = new ArrayList<>();
        if (root == null || !root.isDirectory()) return projects;
        for (VirtualFile child : root.listChildren()) {
            if (child.isDirectory() && isAndroidProject(child)) {
                projects.add(scan(child));
            }
        }
        Collections.sort(projects, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return projects;
    }
}
