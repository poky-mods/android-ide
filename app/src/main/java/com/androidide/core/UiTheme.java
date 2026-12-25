package com.androidide.core;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Shared light/dark resolution for Compose, XML views, and the editor color scheme. */
public final class UiTheme {

    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private UiTheme() {
    }

    /** Whether the currently active UI is dark, honoring light/dark/system preference. */
    public static boolean isDark(Context context) {
        String pref = IdePreferences.getTheme();
        if (IdePreferences.THEME_LIGHT.equals(pref)) {
            return false;
        }
        if (IdePreferences.THEME_DARK.equals(pref)) {
            return true;
        }
        int mask = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Applies the preference to AppCompatDelegate so all activities update in place. */
    public static void apply() {
        String pref = IdePreferences.getTheme();
        int mode;
        if (IdePreferences.THEME_LIGHT.equals(pref)) {
            mode = AppCompatDelegate.MODE_NIGHT_NO;
        } else if (IdePreferences.THEME_DARK.equals(pref)) {
            mode = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode);
        }
        notifyChanged();
    }

    /** Notifies in-process UI subscribers (Compose themes) after a night-mode change. */
    public static void notifyChanged() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    public static void addThemeChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    public static void removeThemeChangeListener(Runnable listener) {
        listeners.remove(listener);
    }

    /** Syncs status/navigation bar icon contrast with the activity's current UI mode. */
    public static void applySystemBars(Activity activity) {
        boolean dark = isDark(activity);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);
    }
}
