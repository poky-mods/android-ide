package com.androidide.storage;

import android.net.Uri;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** {@link VirtualFile} backed by a {@link File} on accessible external storage. */
public final class DiskFile extends VirtualFile {

    private final File root;
    private final File file;

    public DiskFile(File root, File file) {
        this.root = root.getAbsoluteFile();
        this.file = file.getAbsoluteFile();
    }

    public DiskFile(File file) {
        this(file, file);
    }

    @Override
    public String getName() {
        return file.getName();
    }

    @Override
    public String getRelativePath() {
        String rootPath = root.getPath();
        String filePath = file.getPath();
        if (filePath.equals(rootPath)) return "";
        String prefix = rootPath.endsWith(File.separator) ? rootPath : rootPath + File.separator;
        String rel = filePath.startsWith(prefix) ? filePath.substring(prefix.length()) : filePath;
        return rel.replace(File.separatorChar, '/');
    }

    @Override
    public boolean isDirectory() {
        return file.isDirectory();
    }

    @Override
    public boolean exists() {
        return file.exists();
    }

    @Override
    public long lastModified() {
        return file.lastModified();
    }

    @Override
    public long size() {
        return file.length();
    }

    @Override
    public List<VirtualFile> listChildren() throws IOException {
        File[] children = file.listFiles();
        if (children == null) {
            throw new IOException("Cannot list directory: " + file.getAbsolutePath());
        }
        List<VirtualFile> result = new ArrayList<>();
        for (File child : children) {
            result.add(new DiskFile(root, child));
        }
        Collections.sort(result, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });
        return result;
    }

    @Override
    public InputStream openInputStream() throws IOException {
        return Files.newInputStream(file.toPath());
    }

    @Override
    public OutputStream openOutputStream() throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create parent directory: " + parent);
        }
        return Files.newOutputStream(file.toPath());
    }

    @Override
    public VirtualFile createChild(String name, boolean directory) throws IOException {
        File target = new File(file, name);
        if (target.exists()) throw new IOException("Already exists: " + name);
        boolean ok = directory ? target.mkdirs() : target.createNewFile();
        if (!ok) throw new IOException("Could not create: " + name);
        return new DiskFile(root, target);
    }

    @Override
    public VirtualFile findChildOrNull(String name) {
        File target = new File(file, name);
        return target.exists() ? new DiskFile(root, target) : null;
    }

    @Override
    public boolean delete() throws IOException {
        return deleteRecursive(file);
    }

    private static boolean deleteRecursive(File target) throws IOException {
        if (!target.exists()) return true;
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        if (!target.delete()) {
            throw new IOException("Could not delete " + target.getName());
        }
        return true;
    }

    @Override
    public boolean renameTo(String newName) throws IOException {
        File target = new File(file.getParentFile(), newName);
        if (target.exists()) throw new IOException("Already exists: " + newName);
        if (!file.renameTo(target)) {
            throw new IOException("Could not rename " + file.getName() + " to " + newName);
        }
        return true;
    }

    @Override
    public Uri uri() {
        return null;
    }

    @Override
    public File file() {
        return file;
    }

    @Override
    public String toString() {
        return file.getAbsolutePath();
    }
}
