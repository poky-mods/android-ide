package com.itsaky.androidide.managers;

/** Compatibility shim resolving AndroidIDE's common asset paths. */
public final class ToolsManager {
    private ToolsManager() {
    }

    public static String getCommonAsset(String name) {
        return "common/" + name;
    }
}
