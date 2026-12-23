package com.androidide.core;

import com.androidide.gradle.GradleConfig;
import com.androidide.storage.VirtualFile;

/**
 * Metadata for a discovered Android project in the active workspace.
 */
public final class ProjectInfo {

    private final String name;
    private final VirtualFile root;
    private final GradleConfig config;
    private final long lastModified;

    public ProjectInfo(String name, VirtualFile root, GradleConfig config) {
        this.name = name;
        this.root = root;
        this.config = config != null ? config : new GradleConfig();
        this.lastModified = root != null ? root.lastModified() : 0L;
    }

    public String getName() {
        return name;
    }

    public VirtualFile getRoot() {
        return root;
    }

    public GradleConfig getConfig() {
        return config;
    }

    public long getLastModified() {
        return lastModified;
    }

    public String getDisplayName() {
        String appName = config.getApplicationId();
        if (appName == null || appName.isEmpty()) {
            return name;
        }
        return name;
    }

    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        String appId = config.getApplicationId();
        if (appId == null || appId.isEmpty()) appId = config.getNamespace();
        if (appId != null && !appId.isEmpty()) sb.append(appId);
        if (config.getMinSdk() > 0) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append("API ").append(config.getMinSdk()).append('+');
        }
        if (config.getGradleScriptKind() != null) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append(config.getGradleScriptKind());
        }
        return sb.toString();
    }
}
