package com.androidide.storage;

import android.net.Uri;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Unified file handle for both regular filesystem paths and SAF document trees.
 * All IDE features operate on this abstraction so that default storage and custom
 * SAF directories behave identically.
 */
public abstract class VirtualFile {

    public abstract String getName();

    /** Slash-separated path relative to the workspace or project root. */
    public abstract String getRelativePath();

    public abstract boolean isDirectory();

    public abstract boolean exists();

    public abstract long lastModified();

    public abstract long size();

    public abstract List<VirtualFile> listChildren() throws IOException;

    public abstract InputStream openInputStream() throws IOException;

    public abstract OutputStream openOutputStream() throws IOException;

    public String readText() throws IOException {
        try (InputStream in = openInputStream()) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    public void writeText(String content) throws IOException {
        try (OutputStream out = openOutputStream()) {
            out.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.flush();
        }
    }

    public abstract VirtualFile createChild(String name, boolean directory) throws IOException;

    public abstract VirtualFile findChildOrNull(String name);

    public abstract boolean delete() throws IOException;

    public abstract boolean renameTo(String newName) throws IOException;

    /** Returns the Uri for SAF files, or null for plain filesystem files. */
    public abstract Uri uri();

    /** Returns the backing File for disk files, or null for SAF files. */
    public abstract java.io.File file();

    public VirtualFile findChild(String name) {
        VirtualFile child = findChildOrNull(name);
        if (child == null) {
            throw new IOException("Missing child: " + name + " in " + getRelativePath());
        }
        return child;
    }

    public String getExtension() {
        String name = getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(dot + 1).toLowerCase() : "";
    }

    /** Best-effort display path, suitable for the status bar or settings. */
    public String getDisplayPath() {
        return getRelativePath().isEmpty() ? "/" : "/" + getRelativePath();
    }
}
