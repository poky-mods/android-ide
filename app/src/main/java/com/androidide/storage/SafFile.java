package com.androidide.storage;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;

import androidx.documentfile.provider.DocumentFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** {@link VirtualFile} backed by a Storage Access Framework {@link DocumentFile}. */
public final class SafFile extends VirtualFile {

    private final Context context;
    private final Uri treeUri;
    private final DocumentFile rootDoc;
    private final DocumentFile doc;
    private final String relativePath;

    public SafFile(Context context, Uri treeUri, DocumentFile rootDoc,
                   DocumentFile doc, String relativePath) {
        this.context = context.getApplicationContext();
        this.treeUri = treeUri;
        this.rootDoc = rootDoc;
        this.doc = doc;
        this.relativePath = relativePath == null ? "" : relativePath;
    }

    public static SafFile fromTreeUri(Context context, Uri treeUri) throws IOException {
        DocumentFile root = DocumentFile.fromTreeUri(context, treeUri);
        if (root == null || !root.isDirectory() || !root.canRead()) {
            throw new IOException("SAF folder is not accessible");
        }
        return new SafFile(context, treeUri, root, root, "");
    }

    public Uri getTreeUri() {
        return treeUri;
    }

    public DocumentFile documentFile() {
        return doc;
    }

    @Override
    public String getName() {
        String name = doc.getName();
        return name != null ? name : DocumentsContract.getDocumentId(doc.getUri());
    }

    @Override
    public String getRelativePath() {
        return relativePath;
    }

    @Override
    public boolean isDirectory() {
        return doc.isDirectory();
    }

    @Override
    public boolean exists() {
        return doc.exists();
    }

    @Override
    public long lastModified() {
        return doc.lastModified();
    }

    @Override
    public long size() {
        return doc.length();
    }

    @Override
    public List<VirtualFile> listChildren() throws IOException {
        DocumentFile[] files = doc.listFiles();
        List<VirtualFile> result = new ArrayList<>();
        if (files != null) {
            for (DocumentFile child : files) {
                String childPath = relativePath.isEmpty()
                        ? childName(child) : relativePath + "/" + childName(child);
                result.add(new SafFile(context, treeUri, rootDoc, child, childPath));
            }
        }
        Collections.sort(result, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });
        return result;
    }

    private static String childName(DocumentFile child) {
        String name = child.getName();
        return name != null ? name : child.getUri().getLastPathSegment();
    }

    @Override
    public InputStream openInputStream() throws IOException {
        InputStream in = context.getContentResolver().openInputStream(doc.getUri());
        if (in == null) throw new IOException("Cannot open " + getName());
        return in;
    }

    @Override
    public OutputStream openOutputStream() throws IOException {
        OutputStream out = context.getContentResolver().openOutputStream(doc.getUri(), "wt");
        if (out == null) throw new IOException("Cannot write " + getName());
        return out;
    }

    @Override
    public VirtualFile createChild(String name, boolean directory) throws IOException {
        DocumentFile created = directory
                ? doc.createDirectory(name)
                : doc.createFile(MimeTypes.forFileName(name, false), name);
        if (created == null) throw new IOException("Could not create " + name);
        String childPath = relativePath.isEmpty() ? name : relativePath + "/" + name;
        return new SafFile(context, treeUri, rootDoc, created, childPath);
    }

    @Override
    public VirtualFile findChildOrNull(String name) {
        DocumentFile found = doc.findFile(name);
        if (found == null) return null;
        String childPath = relativePath.isEmpty() ? name : relativePath + "/" + name;
        return new SafFile(context, treeUri, rootDoc, found, childPath);
    }

    @Override
    public boolean delete() throws IOException {
        if (!doc.delete()) throw new IOException("Could not delete " + getName());
        return true;
    }

    @Override
    public boolean renameTo(String newName) throws IOException {
        if (!doc.renameTo(newName)) {
            throw new IOException("Could not rename " + getName() + " to " + newName);
        }
        return true;
    }

    @Override
    public Uri uri() {
        return doc.getUri();
    }

    @Override
    public java.io.File file() {
        return null;
    }

    @Override
    public String toString() {
        return getName();
    }
}
