package com.androidide.editor;

import com.androidide.util.FileIO;

import java.io.File;
import java.io.IOException;

/** A file open in the editor, tracking dirty state and on-disk content. */
public final class EditorDocument {

    private final File file;
    private String content;
    private String savedContent;
    private boolean modified;

    public EditorDocument(File file) throws IOException {
        this.file = file;
        this.content = FileIO.read(file);
        this.savedContent = this.content;
    }

    public File getFile() {
        return file;
    }

    public String getName() {
        return file.getName();
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
        this.modified = !content.equals(savedContent);
    }

    public boolean isModified() {
        return modified;
    }

    public void save() throws IOException {
        FileIO.write(file, content);
        savedContent = content;
        modified = false;
    }

    public void reload() throws IOException {
        content = FileIO.read(file);
        savedContent = content;
        modified = false;
    }
}
