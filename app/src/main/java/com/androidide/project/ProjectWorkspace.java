package com.androidide.project;

import com.androidide.core.ProjectInfo;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** In-memory state for the currently open project. */
public final class ProjectWorkspace {

    private File rootDir;
    private ProjectInfo info;
    private final List<File> openFiles = new ArrayList<>();
    private File currentFile;
    private int selectedVariant = 0;
    private final List<String> variants = new ArrayList<>();

    public synchronized void open(File dir) throws IOException {
        if (dir == null || !dir.isDirectory()) {
            throw new IOException("Project directory does not exist: " + dir);
        }
        this.rootDir = dir.getCanonicalFile();
        this.info = GradleConfigParser.parse(this.rootDir);
        this.openFiles.clear();
        this.currentFile = null;
        this.variants.clear();
        this.variants.add("debug");
        this.variants.add("release");
        this.selectedVariant = 0;
    }

    public synchronized void close() {
        rootDir = null;
        info = null;
        openFiles.clear();
        currentFile = null;
        variants.clear();
    }

    public synchronized boolean isOpen() {
        return rootDir != null;
    }

    public synchronized File getRootDir() {
        return rootDir;
    }

    public synchronized ProjectInfo getInfo() {
        return info;
    }

    public synchronized List<File> getOpenFiles() {
        return Collections.unmodifiableList(new ArrayList<>(openFiles));
    }

    public synchronized File getCurrentFile() {
        return currentFile;
    }

    public synchronized void setCurrentFile(File file) {
        if (file != null && !openFiles.contains(file)) {
            openFiles.add(file);
        }
        this.currentFile = file;
    }

    public synchronized void openFile(File file) {
        if (file == null) {
            return;
        }
        if (!openFiles.contains(file)) {
            openFiles.add(file);
        }
        currentFile = file;
    }

    public synchronized void closeFile(File file) {
        int index = openFiles.indexOf(file);
        if (index >= 0) {
            openFiles.remove(index);
        }
        if (currentFile != null && currentFile.equals(file)) {
            currentFile = openFiles.isEmpty() ? null
                    : openFiles.get(Math.min(index, openFiles.size() - 1));
        }
    }

    public synchronized List<String> getVariants() {
        return Collections.unmodifiableList(new ArrayList<>(variants));
    }

    public synchronized String getSelectedVariant() {
        return variants.isEmpty() ? "debug" : variants.get(selectedVariant);
    }

    public synchronized void setSelectedVariant(String variant) {
        int index = variants.indexOf(variant);
        if (index >= 0) {
            selectedVariant = index;
        }
    }

    public synchronized List<File> getJavaSources() {
        if (rootDir == null || info == null) {
            return Collections.emptyList();
        }
        return ProjectScanner.listJavaSources(rootDir, info);
    }

    public synchronized List<File> getAllFiles() {
        if (rootDir == null) {
            return Collections.emptyList();
        }
        return ProjectScanner.listSourceFiles(rootDir);
    }
}
