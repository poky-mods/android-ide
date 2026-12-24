package com.androidide.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Small UTF-8 file helpers used across the IDE. */
public final class FileIO {

    private FileIO() {
    }

    public static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    public static void write(File file, String content) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create directory: " + parent);
        }
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean isTextFile(File file) {
        String name = file.getName().toLowerCase(java.util.Locale.US);
        return name.endsWith(".java") || name.endsWith(".xml") || name.endsWith(".gradle")
                || name.endsWith(".kts") || name.endsWith(".json") || name.endsWith(".properties")
                || name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".pro")
                || name.endsWith(".yml") || name.endsWith(".yaml") || name.endsWith(".html")
                || name.endsWith(".css") || name.endsWith(".js") || name.endsWith(".gitignore")
                || name.endsWith(".cfg") || name.endsWith(".ini") || name.isEmpty();
    }

    public static String fileNameWithoutExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
