package com.androidide.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Utility operations on {@link VirtualFile} trees. */
public final class VirtualFiles {

    private VirtualFiles() {}

    /** Copies a directory tree into {@code parent} under {@code newName}. */
    public static VirtualFile copyTree(VirtualFile source, VirtualFile parent,
                                       String newName) throws IOException {
        if (!source.isDirectory()) throw new IOException("Source is not a directory");
        VirtualFile target = parent.createChild(newName, true);
        copyContents(source, target);
        return target;
    }

    private static void copyContents(VirtualFile source, VirtualFile target) throws IOException {
        for (VirtualFile child : source.listChildren()) {
            if (child.isDirectory()) {
                VirtualFile dir = target.createChild(child.getName(), true);
                copyContents(child, dir);
            } else {
                VirtualFile file = target.createChild(child.getName(), false);
                try (InputStream in = child.openInputStream();
                     OutputStream out = file.openOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                    out.flush();
                }
            }
        }
    }
}
