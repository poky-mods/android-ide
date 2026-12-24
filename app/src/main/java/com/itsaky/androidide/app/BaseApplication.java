package com.itsaky.androidide.app;

import android.content.Context;
import android.content.res.Resources;

/** Compatibility shim exposing Android resources to the ported template constraint verifier. */
public final class BaseApplication {

    private static Context instance;

    public static void setInstance(Context context) {
        instance = context == null ? null : context.getApplicationContext();
    }

    public static boolean isInitialized() {
        return instance != null;
    }

    public static Context getBaseInstance() {
        if (instance == null) {
            throw new IllegalStateException("BaseApplication.setInstance(Context) has not been called");
        }
        return instance;
    }

    public static String getString(int resId) {
        return getBaseInstance().getString(resId);
    }

    public static Resources getResources() {
        return getBaseInstance().getResources();
    }
}
