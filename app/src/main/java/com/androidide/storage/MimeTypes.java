package com.androidide.storage;

import android.provider.DocumentsContract;

/** MIME type lookup used when creating documents inside SAF trees. */
public final class MimeTypes {

    private MimeTypes() {}

    public static String forFileName(String name, boolean directory) {
        if (directory) return DocumentsContract.Document.MIME_TYPE_DIR;
        String lower = name.toLowerCase();
        int dot = lower.lastIndexOf('.');
        String ext = dot >= 0 ? lower.substring(dot + 1) : "";
        switch (ext) {
            case "java": return "text/x-java-source";
            case "kt":
            case "kts": return "text/x-kotlin";
            case "gradle": return "text/x-groovy";
            case "xml": return "text/xml";
            case "json": return "application/json";
            case "properties":
            case "pro":
            case "txt":
            case "md": return "text/plain";
            case "png": return "image/png";
            case "jpg":
            case "jpeg": return "image/jpeg";
            case "webp": return "image/webp";
            case "svg": return "image/svg+xml";
            default: return "application/octet-stream";
        }
    }
}
