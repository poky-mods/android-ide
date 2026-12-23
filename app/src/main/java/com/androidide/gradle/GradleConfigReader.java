package com.androidide.gradle;

import com.androidide.storage.VirtualFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Static, non-executing reader for Gradle Kotlin DSL ({@code build.gradle.kts})
 * and Groovy ({@code build.gradle}) scripts.
 * <p>
 * Only text patterns are inspected. No Gradle daemon, JDK, or compiler is invoked.
 */
public final class GradleConfigReader {

    private static final Pattern STRING_ASSIGN = Pattern.compile(
            "\\b(%1$s)\\s*(?:=[^\\n]*?|\\()\\s*[\"']([^\"']+)[\"']");

    private static final Pattern INT_ASSIGN = Pattern.compile(
            "\\b(%1$s)\\s*(?:=\\s*|\\()\\s*(\\d+)");

    private static final Pattern INT_PROP_ASSIGN = Pattern.compile(
            "\\b(%1$s)\\s*=\\s*(\\d+)");

    private static final Pattern BLOCK_HEADER = Pattern.compile(
            "\\b(%1$s)\\s*\\{");

    private static final Pattern NAMED_BLOCK_HEADER = Pattern.compile(
            "\\b(%1$s)\\s*\\{");

    private GradleConfigReader() {}

    public static GradleConfig read(VirtualFile projectRoot) {
        GradleConfig config = new GradleConfig();
        if (projectRoot == null) return config;

        VirtualFile appKts = projectRoot.findChild("app").findChildOrNull("build.gradle.kts");
        VirtualFile appGroovy = projectRoot.findChild("app").findChildOrNull("build.gradle");
        VirtualFile script = appKts != null ? appKts : appGroovy;
        if (script == null) {
            script = firstNonNull(
                    projectRoot.findChildOrNull("build.gradle.kts"),
                    projectRoot.findChildOrNull("build.gradle"));
        }
        if (script == null) return config;

        config.setGradleScriptKind(script.getName().endsWith(".kts")
                ? GradleConfig.KIND_KTS : GradleConfig.KIND_GROOVY);
        try {
            parseInto(script.readText(), config);
        } catch (IOException ignored) {
            // Keep default values when the script cannot be read.
        }
        return config;
    }

    public static GradleConfig parse(String scriptText, String scriptKind) {
        GradleConfig config = new GradleConfig();
        config.setGradleScriptKind(scriptKind);
        parseInto(scriptText, config);
        return config;
    }

    private static VirtualFile firstNonNull(VirtualFile a, VirtualFile b) {
        return a != null ? a : b;
    }

    private static void parseInto(String rawScript, GradleConfig config) {
        if (rawScript == null || rawScript.isEmpty()) return;
        String script = stripComments(rawScript);

        readString(script, "applicationId", config::setApplicationId);
        readString(script, "namespace", config::setNamespace);
        readString(script, "versionName", config::setVersionName);

        readInt(script, "compileSdk", config::setCompileSdk);
        readInt(script, "compileSdkVersion", config::setCompileSdk);
        readInt(script, "minSdk", config::setMinSdk);
        readInt(script, "minSdkVersion", config::setMinSdk);
        readInt(script, "targetSdk", config::setTargetSdk);
        readInt(script, "targetSdkVersion", config::setTargetSdk);
        readInt(script, "versionCode", config::setVersionCode);

        String dependencies = extractBlock(script, "dependencies");
        if (dependencies != null) {
            for (String line : dependencies.split("\\R")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                if (isDependencyLine(trimmed)) {
                    config.getDependencies().add(trimmed);
                }
            }
        }

        String android = extractBlock(script, "android");
        String scope = android != null ? android : script;

        String resourceConfigs = extractBlock(scope, "androidResources");
        if (resourceConfigs == null) resourceConfigs = extractBlock(scope, "resourceConfigurations");
        if (resourceConfigs != null) {
            collectQuotedTokens(resourceConfigs, config.getResourceConfigurations());
        }
        collectResourceListAssignments(scope, config.getResourceConfigurations());

        String buildTypes = extractBlock(scope, "buildTypes");
        if (buildTypes != null) {
            collectNamedBlocks(buildTypes, "buildTypes", config.getBuildTypes());
        }
        String sourceSets = extractBlock(scope, "sourceSets");
        if (sourceSets != null) {
            collectNamedBlocks(sourceSets, "sourceSets", config.getSourceSets());
        }
    }

    private static void readString(String script, String key,
                                   java.util.function.Consumer<String> setter) {
        Matcher m = Pattern.compile(String.format(STRING_ASSIGN.pattern(), key))
                .matcher(script);
        if (m.find()) {
            setter.accept(m.group(2));
        }
    }

    private static void readInt(String script, String key,
                                java.util.function.IntConsumer setter) {
        Matcher m = Pattern.compile(String.format(INT_ASSIGN.pattern(), key))
                .matcher(script);
        if (m.find()) {
            setter.accept(Integer.parseInt(m.group(2)));
        }
    }

    private static boolean isDependencyLine(String line) {
        return line.matches("(?i)^(implementation|api|compileOnly|runtimeOnly|testImplementation|"
                + "androidTestImplementation|debugImplementation|releaseImplementation|"
                + "kapt|ksp|annotationProcessor|classpath)\\s*[(\\s].*");
    }

    /**
     * Extracts the body of the first {@code header { ... }} block using brace matching
     * that ignores braces inside string literals.
     */
    public static String extractBlock(String script, String headerName) {
        Matcher header = Pattern.compile(String.format(BLOCK_HEADER.pattern(),
                Pattern.quote(headerName))).matcher(script);
        if (!header.find()) return null;
        int start = header.end();
        int depth = 1;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean escaped = false;
        for (int i = start; i < script.length(); i++) {
            char c = script.charAt(i);
            if (escaped) { escaped = false; continue; }
            if (c == '\\' && (inSingle || inDouble)) { escaped = true; continue; }
            if (c == '\'' && !inDouble) { inSingle = !inSingle; continue; }
            if (c == '"' && !inSingle) { inDouble = !inDouble; continue; }
            if (inSingle || inDouble) continue;
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return script.substring(start, i);
            }
        }
        return script.substring(start);
    }

    private static void collectNamedBlocks(String scope, String parent,
                                           Map<String, List<String>> target) {
        Matcher matcher = Pattern.compile("([A-Za-z_][A-Za-z0-9_]*)\\s*\\{")
                .matcher(scope);
        while (matcher.find()) {
            String name = matcher.group(1);
            if ("if".equals(name) || "when".equals(name) || "else".equals(name)) continue;
            String body = extractBlockFrom(scope, matcher.end());
            List<String> lines = new ArrayList<>();
            for (String line : body.split("\\R")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) lines.add(trimmed);
            }
            target.put(name, lines);
            // Advance past this block to avoid nested blocks being treated as siblings.
            int consumed = matcher.end() + body.length() + 1;
            if (consumed >= scope.length()) break;
            matcher.region(consumed, scope.length());
        }
    }

    private static String extractBlockFrom(String script, int start) {
        int depth = 1;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean escaped = false;
        for (int i = start; i < script.length(); i++) {
            char c = script.charAt(i);
            if (escaped) { escaped = false; continue; }
            if (c == '\\' && (inSingle || inDouble)) { escaped = true; continue; }
            if (c == '\'' && !inDouble) { inSingle = !inSingle; continue; }
            if (c == '"' && !inSingle) { inDouble = !inDouble; continue; }
            if (inSingle || inDouble) continue;
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return script.substring(start, i);
            }
        }
        return script.substring(start);
    }

    private static void collectQuotedTokens(String text, List<String> target) {
        Matcher m = Pattern.compile("[\"']([^\"']+)[\"']").matcher(text);
        while (m.find()) {
            if (!target.contains(m.group(1))) target.add(m.group(1));
        }
    }

    private static void collectResourceListAssignments(String scope, List<String> target) {
        Matcher m = Pattern.compile(
                "\\b(?:resourceConfigurations|resConfigs)\\s*(?:\\+=|\\.addAll\\(|\\s+)\\s*"
                        + "(?:listOf\\()?([^\\n)]*)", Pattern.MULTILINE).matcher(scope);
        while (m.find()) {
            collectQuotedTokens(m.group(1), target);
        }
    }

    /** Removes // line comments and /* block comments * / while preserving string literals. */
    public static String stripComments(String script) {
        StringBuilder out = new StringBuilder(script.length());
        boolean inSingle = false;
        boolean inDouble = false;
        boolean escaped = false;
        boolean inBlockComment = false;
        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            char next = i + 1 < script.length() ? script.charAt(i + 1) : '\0';
            if (inBlockComment) {
                if (c == '*' && next == '/') { inBlockComment = false; i++; out.append(' '); }
                continue;
            }
            if (escaped) { escaped = false; out.append(c); continue; }
            if ((inSingle || inDouble) && c == '\\') { escaped = true; out.append(c); continue; }
            if (c == '\'' && !inDouble) { inSingle = !inSingle; out.append(c); continue; }
            if (c == '"' && !inSingle) { inDouble = !inDouble; out.append(c); continue; }
            if (!inSingle && !inDouble) {
                if (c == '/' && next == '/') {
                    while (i < script.length() && script.charAt(i) != '\n') i++;
                    if (i < script.length()) out.append('\n');
                    continue;
                }
                if (c == '/' && next == '*') { inBlockComment = true; i++; out.append(' '); continue; }
            }
            out.append(c);
        }
        return out.toString();
    }

    /** Convenience pattern accessor for callers that need to locate scalar assignments. */
    public static Pattern assignmentPattern(String key, boolean intValue) {
        String pattern = intValue ? INT_PROP_ASSIGN.pattern() : STRING_ASSIGN.pattern();
        return Pattern.compile(String.format(pattern, Pattern.quote(key)));
    }

    /** Returns a mutable copy of extracted build-type names. */
    public static Map<String, List<String>> copyMap(Map<String, List<String>> source) {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : source.entrySet()) {
            copy.put(e.getKey(), new ArrayList<>(e.getValue()));
        }
        return copy;
    }
}
