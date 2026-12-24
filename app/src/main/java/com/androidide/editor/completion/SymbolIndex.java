package com.androidide.editor.completion;

import com.androidide.core.Environment;
import com.androidide.core.SdkManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Indexes Android SDK classes and project Java symbols for code completion. */
public final class SymbolIndex {

    private static final Pattern CLASS_DECL = Pattern.compile(
            "\\b(?:class|interface|enum|@interface)\\s+([A-Za-z_$][\\w$]*)");
    private static final Pattern METHOD_DECL = Pattern.compile(
            "\\b(?:public|protected|private|static|final|abstract|synchronized|native|default)\\b" +
            "[\\w\\s<>\\[\\],.?]*\\b([A-Za-z_$][\\w$]*)\\s*\\(");
    private static final Pattern FIELD_DECL = Pattern.compile(
            "\\b(?:public|protected|private|static|final)\\s+[\\w<>\\[\\].]+\\s+" +
            "([A-Za-z_$][\\w$]*)\\s*[=;]");
    private static final Pattern LOCAL_DECL = Pattern.compile(
            "\\b([A-Za-z_$][\\w$]*)\\s*=\\s*(?:new\\s+[A-Za-z_$][\\w$.]*\\s*\\(|[0-9\"'])");

    private final Set<String> androidClasses = Collections.synchronizedSet(new HashSet<>());
    private final Set<String> projectSymbols = Collections.synchronizedSet(new HashSet<>());
    private int indexedApi = -1;

    public synchronized void indexSdk(int api) {
        if (indexedApi == api && !androidClasses.isEmpty()) {
            return;
        }
        androidClasses.clear();
        indexedApi = api;
        File jar = Environment.getAndroidJar(api);
        if (!jar.isFile()) {
            return;
        }
        try (ZipFile zip = new ZipFile(jar)) {
            java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.endsWith(".class") && !name.contains("$")) {
                    String cls = name.substring(0, name.length() - 6).replace('/', '.');
                    androidClasses.add(cls);
                    int lastDot = cls.lastIndexOf('.');
                    if (lastDot >= 0) {
                        androidClasses.add(cls.substring(lastDot + 1));
                    }
                }
            }
        } catch (IOException ignored) {
            // Completion still works with project symbols.
        }
    }

    public void indexProjectSources(List<File> javaSources) {
        projectSymbols.clear();
        for (File file : javaSources) {
            try {
                String source = com.androidide.util.FileIO.read(file);
                Matcher m = CLASS_DECL.matcher(source);
                while (m.find()) {
                    projectSymbols.add(m.group(1));
                }
                m = METHOD_DECL.matcher(source);
                while (m.find()) {
                    projectSymbols.add(m.group(1));
                }
                m = FIELD_DECL.matcher(source);
                while (m.find()) {
                    projectSymbols.add(m.group(1));
                }
            } catch (IOException ignored) {
                // Skip unreadable files.
            }
        }
    }

    public List<String> suggestionsFor(String source, int line, int column, String prefix) {
        Set<String> results = new java.util.LinkedHashSet<>();
        String lower = prefix.toLowerCase(Locale.US);
        for (String symbol : collectLocalSymbols(source, line)) {
            if (symbol.toLowerCase(Locale.US).startsWith(lower)) {
                results.add(symbol);
            }
        }
        for (String symbol : projectSymbols) {
            if (symbol.toLowerCase(Locale.US).startsWith(lower)) {
                results.add(symbol);
            }
        }
        for (String cls : androidClasses) {
            if (cls.toLowerCase(Locale.US).startsWith(lower)) {
                results.add(cls);
                if (results.size() >= 120) {
                    break;
                }
            }
        }
        List<String> list = new ArrayList<>(results);
        Collections.sort(list, (a, b) -> {
            boolean aUpper = !a.isEmpty() && Character.isUpperCase(a.charAt(0));
            boolean bUpper = !b.isEmpty() && Character.isUpperCase(b.charAt(0));
            if (aUpper != bUpper) {
                return aUpper ? -1 : 1;
            }
            return a.compareToIgnoreCase(b);
        });
        return list;
    }

    public List<String> getAndroidClasses(String prefix) {
        List<String> result = new ArrayList<>();
        String lower = prefix.toLowerCase(Locale.US);
        synchronized (androidClasses) {
            for (String cls : androidClasses) {
                if (cls.toLowerCase(Locale.US).startsWith(lower)) {
                    result.add(cls);
                    if (result.size() >= 150) {
                        break;
                    }
                }
            }
        }
        Collections.sort(result);
        return result;
    }

    private static Set<String> collectLocalSymbols(String source, int line) {
        Set<String> symbols = new HashSet<>(Arrays.asList(
                "this", "super", "true", "false", "null", "return", "if", "else", "for",
                "while", "new", "import", "package", "class", "interface", "extends",
                "implements", "public", "private", "protected", "static", "final",
                "void", "int", "boolean", "String", "Object", "Override", "onCreate",
                "setContentView", "findViewById", "Bundle", "Context", "Intent",
                "TextView", "Button", "LinearLayout", "R"));
        String[] lines = source.split("\\R", -1);
        int limit = Math.min(lines.length, line + 1);
        for (int i = 0; i < limit; i++) {
            Matcher m = LOCAL_DECL.matcher(lines[i]);
            while (m.find()) {
                symbols.add(m.group(1));
            }
        }
        return symbols;
    }

    /** Returns the identifier prefix immediately before the cursor. */
    public static String prefixBefore(String source, int line, int column) {
        String[] lines = source.split("\\R", -1);
        if (line < 0 || line >= lines.length) {
            return "";
        }
        String text = lines[line];
        int end = Math.min(column, text.length());
        int start = end;
        while (start > 0 && (Character.isJavaIdentifierPart(text.charAt(start - 1))
                || text.charAt(start - 1) == '.')) {
            start--;
        }
        String raw = text.substring(start, end);
        int dot = raw.lastIndexOf('.');
        return dot >= 0 ? raw.substring(dot + 1) : raw;
    }

    public boolean isSdkIndexed() {
        return !androidClasses.isEmpty();
    }
}
