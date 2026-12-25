package com.androidide.core;

import android.app.Application;
import android.content.res.Configuration;

import com.androidide.crash.CrashHandler;
import com.androidide.project.ProjectWorkspace;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Application entry point: initializes directories, preferences, and workspace. */
public final class IdeApplication extends Application {

    private static ProjectWorkspace workspace;
    private static final List<Runnable> PREFERENCE_LISTENERS = new CopyOnWriteArrayList<>();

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
        UiTheme.apply();
    }

    public static ProjectWorkspace getWorkspace() {
        return workspace;
    }

    public static void applyTheme() {
        UiTheme.apply();
    }

    /** Notifies live screens (such as the editor) that preferences changed. */
    public static void addPreferencesListener(Runnable listener) {
        PREFERENCE_LISTENERS.add(listener);
    }

    public static void removePreferencesListener(Runnable listener) {
        PREFERENCE_LISTENERS.remove(listener);
    }

    public static void notifyPreferencesChanged() {
        for (Runnable listener : PREFERENCE_LISTENERS) {
            listener.run();
        }
    }
}
