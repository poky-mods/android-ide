package com.androidide.project;

import com.androidide.core.ProjectInfo;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Scans a standard Android project directory tree. */
public final class ProjectScanner {

    private static final List<String> IGNORED_DIRS = Arrays.asList(
            ".git", ".gradle", ".idea", "build", ".cxx", "captures", "node_modules");

    private ProjectScanner() {
    }

    public static List<File> listSourceFiles(File root) {
        List<File> files = new ArrayList<>();
        collect(root, files);
        Collections.sort(files, Comparator.comparing(File::getAbsolutePath));
        return files;
    }

    public static List<File> listJavaSources(File root, ProjectInfo info) {
        List<File> result = new ArrayList<>();
        for (File file : listSourceFiles(root)) {
            if (file.getName().endsWith(".java") && isInJavaSource(file, root, info)) {
                result.add(file);
            }
        }
        return result;
    }

    public static boolean isInJavaSource(File file, File root, ProjectInfo info) {
        String rel = relativePath(root, file);
        String srcDir = normalize(info.sourceDir);
        if (!srcDir.isEmpty() && rel.startsWith(srcDir + "/")) {
            return true;
        }
        return rel.startsWith("src/") && rel.contains("/java/");
    }

    public static boolean isAndroidProject(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return false;
        }
        if (new File(dir, "src/main/AndroidManifest.xml").isFile()) {
            return true;
        }
        File app = new File(dir, "app");
        return new File(app, "src/main/AndroidManifest.xml").isFile();
    }

    public static String relativePath(File root, File file) {
        String rp = root.getAbsolutePath();
        String fp = file.getAbsolutePath();
        if (fp.startsWith(rp)) {
            return fp.substring(rp.length()).replace(File.separatorChar, '/').replaceFirst("^/+", "");
        }
        return fp.replace(File.separatorChar, '/');
    }

    public static String languageForFile(File file) {
        String name = file.getName().toLowerCase(java.util.Locale.US);
        if (name.endsWith(".java")) {
            return "java";
        }
        if (name.endsWith(".xml")) {
            return "xml";
        }
        if (name.endsWith(".gradle") || name.endsWith(".gradle.kts")) {
            return "groovy";
        }
        if (name.endsWith(".json")) {
            return "json";
        }
        if (name.endsWith(".properties") || name.endsWith(".pro") || name.endsWith(".txt")
                || name.endsWith(".md") || name.endsWith(".gitignore") || name.endsWith(".yml")) {
            return "text";
        }
        return "text";
    }

    private static void collect(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        Arrays.sort(children, Comparator.comparing(File::getName));
        for (File child : children) {
            String name = child.getName();
            if (child.isDirectory()) {
                if (!IGNORED_DIRS.contains(name) && !name.endsWith(".apk")) {
                    collect(child, out);
                }
            } else if (!name.endsWith(".class") && !name.endsWith(".jar")
                    && !name.endsWith(".dex") && !name.endsWith(".apk")) {
                out.add(child);
            }
        }
    }

    private static String normalize(String path) {
        if (path == null) {
            return "";
        }
        return path.replace('\\', '/').replaceAll("^/+|/+$", "");
    }
}
