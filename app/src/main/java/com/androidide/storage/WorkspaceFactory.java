package com.androidide.storage;

import android.content.Context;
import android.net.Uri;

import com.androidide.IdeApplication;
import com.androidide.core.IdePreferences;

import java.io.IOException;

/** Opens the workspace described by persisted preferences, with safe fallback. */
public final class WorkspaceFactory {

    private WorkspaceFactory() {}

    public static WorkspaceManager open(Context context) throws IOException {
        IdePreferences prefs = IdeApplication.getPreferences();
        if ("saf".equals(prefs.getWorkspaceMode())) {
            Uri uri = prefs.getSafTreeUri();
            if (uri != null && StoragePermissions.hasPersistedSafPermission(context, uri)) {
                return new SafWorkspace(context, uri);
            }
            prefs.setWorkspaceModeDisk();
        }
        return new FileSystemWorkspace(prefs.getCustomDiskPath());
    }
}
