package com.androidide.core;

import android.app.Application;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

import com.androidide.crash.CrashHandler;
import com.androidide.project.ProjectWorkspace;

/** Application entry point: initializes directories, preferences, and workspace. */
public final class IdeApplication extends Application {

    private static ProjectWorkspace workspace;

    @Override
    public void onCreate() {
        super.onCreate();
        // CrashHandler must be first: it installs the uncaught-exception funnel and the ANR
        // watchdog, and anything installed before it could throw uncaught.
        CrashHandler.install(this);
        Environment.init(this);
        IdePreferences.init(this);
        com.itsaky.androidide.app.BaseApplication.setInstance(this);
        workspace = new ProjectWorkspace();
        applyTheme();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyTheme();
    }

    public static ProjectWorkspace getWorkspace() {
        return workspace;
    }

    public static void applyTheme() {
        String theme = IdePreferences.getTheme();
        if (IdePreferences.THEME_LIGHT.equals(theme)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (IdePreferences.THEME_DARK.equals(theme)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }
}
