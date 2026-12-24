package com.androidide.core;

import android.content.Context;

import java.io.File;

/**
 * App-private directory layout used by the IDE. Nothing is installed into
 * shared storage or a Termux home; all tools and platform jars live here.
 */
public final class Environment {

    private static File home;
    private static File projectsDir;
    private static File platformsDir;
    private static File toolsDir;
    private static File cacheDir;
    private static File logsDir;

    private Environment() {
    }

    public static void init(Context context) {
        File base = context.getFilesDir();
        home = base;
        projectsDir = new File(base, "projects");
        platformsDir = new File(base, "platforms");
        toolsDir = new File(base, "tools");
        cacheDir = new File(context.getCacheDir(), "ide");
        logsDir = new File(base, "logs");

        mkdirs(projectsDir, platformsDir, toolsDir, cacheDir, logsDir);
    }

    private static void mkdirs(File... dirs) {
        for (File dir : dirs) {
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Cannot create IDE directory: " + dir);
            }
        }
    }

    public static File getHome() {
        return require(home);
    }

    public static File getProjectsDir() {
        return require(projectsDir);
    }

    public static File getPlatformsDir() {
        return require(platformsDir);
    }

    public static File getToolsDir() {
        return require(toolsDir);
    }

    public static File getCacheDir() {
        return require(cacheDir);
    }

    public static File getLogsDir() {
        return require(logsDir);
    }

    /** Directory holding a platform's android.jar, e.g. platforms/android-30. */
    public static File getPlatformDir(int api) {
        return new File(getPlatformsDir(), "android-" + api);
    }

    public static File getAndroidJar(int api) {
        return new File(getPlatformDir(api), "android.jar");
    }

    private static File require(File dir) {
        if (dir == null) {
            throw new IllegalStateException("Environment.init(Context) has not been called");
        }
        return dir;
    }
}
