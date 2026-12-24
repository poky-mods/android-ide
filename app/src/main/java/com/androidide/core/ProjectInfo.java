package com.androidide.core;

import java.util.ArrayList;
import java.util.List;

/** Project configuration extracted from Gradle DSL files (never executed). */
public final class ProjectInfo {

    public String rootPath = "";
    public String name = "";
    public String applicationId = "";
    public String namespace = "";
    public int compileSdk = IdePreferences.DEFAULT_SDK;
    public int minSdk = 26;
    public int targetSdk = IdePreferences.DEFAULT_SDK;
    public int versionCode = 1;
    public String versionName = "1.0";
    public String sourceDir = "src/main/java";
    public String manifestPath = "src/main/AndroidManifest.xml";
    public String resDir = "src/main/res";
    public String assetsDir = "src/main/assets";
    public final List<String> dependencies = new ArrayList<>();
    public final List<String> unsupportedFeatures = new ArrayList<>();
    public final List<String> gradleFiles = new ArrayList<>();

    public boolean hasUnsupportedFeatures() {
        return !unsupportedFeatures.isEmpty();
    }

    /** Returns the platform API actually available for compilation. */
    public int resolveCompileSdk() {
        int api = compileSdk;
        if (SdkManager.isPlatformInstalled(api)) {
            return api;
        }
        if (SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK)) {
            return IdePreferences.DEFAULT_SDK;
        }
        List<Integer> installed = SdkManager.getInstalledPlatforms();
        return installed.isEmpty() ? api : installed.get(installed.size() - 1);
    }

    public String getEffectiveApplicationId() {
        if (!applicationId.isEmpty()) {
            return applicationId;
        }
        if (!namespace.isEmpty()) {
            return namespace;
        }
        return "com.example.app";
    }

    @Override
    public String toString() {
        return name + " (" + getEffectiveApplicationId() + ")";
    }
}
