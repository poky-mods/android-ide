package com.androidide;

import android.app.Application;

import com.androidide.core.IdePreferences;

/**
 * Application entry point for Android-Ide.
 * <p>
 * Holds process-wide preferences and performs no compilation or Gradle execution.
 */
public class IdeApplication extends Application {

    private static IdePreferences preferences;

    @Override
    public void onCreate() {
        super.onCreate();
        preferences = new IdePreferences(this);
        preferences.applyTheme();
    }

    public static IdePreferences getPreferences() {
        return preferences;
    }
}
