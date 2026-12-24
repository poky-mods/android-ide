package com.androidide.project;

import com.androidide.core.IdePreferences;
import com.androidide.core.ProjectInfo;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Gradle DSL files as plain-text configuration inputs. Gradle is never
 * executed; unsupported DSL features are reported as diagnostics.
 */
public final class GradleConfigParser {

    private static final Pattern ASSIGNMENT = Pattern.compile(
            "(?:\\b(\\w+)\\s*(?:\\+\\+|--)?\\s*(?:=|:=)\\s*)" +
            "(?:['\"]([^'\"]+)['\"]|(\\d+[Ll]?))");
    private static final Pattern FUNCTION_CALL = Pattern.compile(
            "\\b([A-Za-z_][\\w.]*)\\s*\\(?\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern NUMBER_IN_CALL = Pattern.compile(
            "\\b([A-Za-z_][\\w.]*)\\s*\\(?\\s*(\\d+)");
    private static final Pattern DEPENDENCY = Pattern.compile(
            "^\\s*(?:implementation|api|compileOnly|runtimeOnly|annotationProcessor|" +
            "testImplementation|androidTestImplementation|kapt|ksp|debugImplementation)\\s*" +
            "[( ]\\s*['\"]([^'\"]+)['\"]", Pattern.MULTILINE);
    private static final Pattern PLUGIN = Pattern.compile(
            "\\bid\\s*\\(\\s*['\"]([^'\"]+)['\"]\\s*\\)");

    private GradleConfigParser() {
    }

    public static ProjectInfo parse(File rootDir) throws IOException {
        ProjectInfo info = new ProjectInfo();
        info.rootPath = rootDir.getAbsolutePath();
        info.name = rootDir.getName();

        File settings = firstExisting(rootDir,
                "settings.gradle.kts", "settings.gradle");
        if (settings != null) {
            info.gradleFiles.add(relativize(rootDir, settings));
            parseSettings(read(settings), info);
        }

        File properties = new File(rootDir, "gradle.properties");
        if (properties.isFile()) {
            info.gradleFiles.add(relativize(rootDir, properties));
            parseProperties(read(properties), info);
        }

        File rootBuild = firstExisting(rootDir,
                "build.gradle.kts", "build.gradle");
        if (rootBuild != null) {
            info.gradleFiles.add(relativize(rootDir, rootBuild));
            parseRootBuild(read(rootBuild), info);
        }

        List<File> moduleBuilds = findModuleBuildScripts(rootDir);
        File appBuild = chooseAppModule(rootDir, moduleBuilds);
        if (appBuild != null) {
            info.gradleFiles.add(relativize(rootDir, appBuild));
            parseModuleBuild(read(appBuild), info);
            File moduleManifest = new File(appBuild.getParentFile(), "src/main/AndroidManifest.xml");
            if (moduleManifest.isFile()) {
                info.manifestPath = relativize(rootDir, moduleManifest);
                info.sourceDir = joinPath(new File(appBuild.getParentFile()).getName(), "src/main/java");
                info.resDir = joinPath(new File(appBuild.getParentFile()).getName(), "src/main/res");
                info.assetsDir = joinPath(new File(appBuild.getParentFile()).getName(), "src/main/assets");
            }
        }

        if (info.manifestPath == null && new File(rootDir, "src/main/AndroidManifest.xml").isFile()) {
            info.manifestPath = "src/main/AndroidManifest.xml";
            info.sourceDir = "src/main/java";
            info.resDir = "src/main/res";
            info.assetsDir = "src/main/assets";
        }
        return info;
    }

    public static ProjectInfo parseText(String settingsText, String propertiesText,
                                        String rootBuildText, String moduleBuildText) {
        ProjectInfo info = new ProjectInfo();
        if (settingsText != null) {
            parseSettings(settingsText, info);
        }
        if (propertiesText != null) {
            parseProperties(propertiesText, info);
        }
        if (rootBuildText != null) {
            parseRootBuild(rootBuildText, info);
        }
        if (moduleBuildText != null) {
            parseModuleBuild(moduleBuildText, info);
        }
        return info;
    }

    private static void parseSettings(String text, ProjectInfo info) {
        Matcher name = Pattern.compile(
                "rootProject\\.name\\s*=\\s*['\"]([^'\"]+)['\"]").matcher(text);
        if (name.find()) {
            info.name = name.group(1);
        }
        Matcher projectDir = Pattern.compile(
                "project\\s*\\(\\s*['\"]:([^'\"]+)['\"]\\s*\\)\\s*\\.projectDir\\s*=" +
                "\\s*(?:file\\s*\\(\\s*)?['\"]([^'\"]+)['\"]").matcher(text);
        if (projectDir.find()) {
            info.sourceDir = joinPath(projectDir.group(2), "src/main/java");
            info.manifestPath = joinPath(projectDir.group(2), "src/main/AndroidManifest.xml");
            info.resDir = joinPath(projectDir.group(2), "src/main/res");
            info.assetsDir = joinPath(projectDir.group(2), "src/main/assets");
        }
        warnUnsupported(text, "settings.gradle", info);
    }

    private static void parseProperties(String text, ProjectInfo info) {
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue;
            }
            int eq = trimmed.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String key = trimmed.substring(0, eq).trim();
            String value = trimmed.substring(eq + 1).trim();
            switch (key) {
                case "android.useAndroidX":
                    if ("false".equalsIgnoreCase(value)) {
                        info.unsupportedFeatures.add("AndroidX is disabled (useAndroidX=false)");
                    }
                    break;
                case "org.gradle.jvmargs":
                    // Informational only: our compiler runs on the device JVM.
                    break;
                default:
                    break;
            }
        }
    }

    private static void parseRootBuild(String text, ProjectInfo info) {
        // Root build.gradle often declares versions in ext / buildscript blocks.
        applyAssignments(text, info, false);
        warnUnsupported(text, "root build.gradle", info);
    }

    private static void parseModuleBuild(String text, ProjectInfo info) {
        String stripped = stripComments(text);
        applyAssignments(stripped, info, true);
        applyCalls(stripped, info);

        Matcher deps = DEPENDENCY.matcher(stripped);
        while (deps.find()) {
            String coord = deps.group(1);
            if (!info.dependencies.contains(coord)) {
                info.dependencies.add(coord);
            }
        }

        Matcher plugins = PLUGIN.matcher(stripped);
        while (plugins.find()) {
            String id = plugins.group(1);
            if (id.startsWith("org.jetbrains.kotlin")) {
                noteOnce(info, "Kotlin plugin '" + id + "' is ignored (Java-only IDE)");
            } else if (id.startsWith("com.android.")) {
                // Android application/library plugin is expected.
            } else {
                noteOnce(info, "Gradle plugin '" + id + "' is not executed");
            }
        }

        // Detect Android DSL blocks and features that cannot be translated.
        if (Pattern.compile("\\b(?:externalNativeBuild|cmake|ndkBuild)\\b").matcher(stripped).find()) {
            noteOnce(info, "Native/CMake builds are not supported by the lightweight compiler");
        }
        if (Pattern.compile("\\b(?:kapt|ksp)\\b").matcher(stripped).find()) {
            noteOnce(info, "Kotlin annotation processing (kapt/ksp) is ignored");
        }
        if (Pattern.compile("\\bbuildTypes\\s*\\{").matcher(stripped).find()) {
            if (Pattern.compile("\\b(?:minifyEnabled\\s*=\\s*true|proguardFiles)\\b")
                    .matcher(stripped).find()) {
                noteOnce(info, "R8/ProGuard minification is not supported");
            }
            if (Pattern.compile("\\b(?:signingConfig|signingConfigs)\\b")
                    .matcher(stripped).find()) {
                noteOnce(info, "Gradle signingConfigs are not applied; use IDE APK signing");
            }
        }
        if (Pattern.compile("\\bproductFlavors\\s*\\{|\\bsourceSets\\s*\\{")
                .matcher(stripped).find()) {
            noteOnce(info, "Product flavors and custom sourceSets are only partially supported");
        }
        if (Pattern.compile("\\baaptOptions\\s*\\{|\\bpackagingOptions\\s*\\{")
                .matcher(stripped).find()) {
            noteOnce(info, "Advanced aaptOptions/packagingOptions are not translated");
        }
        if (Pattern.compile("\\bviewBinding\\s*=\\s*true|\\bdataBinding\\s*=\\s*true")
                .matcher(stripped).find()) {
            noteOnce(info, "Gradle data/view binding code generation is not supported");
        }
        if (Pattern.compile("\\bcomposeOptions\\s*\\{|\\bkotlinCompilerExtensionVersion\\b")
                .matcher(stripped).find()) {
            noteOnce(info, "Jetpack Compose / Kotlin compiler options are ignored");
        }
        warnUnsupported(stripped, "build.gradle", info);
    }

    private static void applyAssignments(String text, ProjectInfo info, boolean androidBlock) {
        Matcher matcher = ASSIGNMENT.matcher(text);
        while (matcher.find()) {
            String key = matcher.group(1);
            String stringVal = matcher.group(2);
            String numVal = matcher.group(3);
            if (key == null) {
                continue;
            }
            switch (key) {
                case "compileSdk":
                case "compileSdkVersion":
                    if (numVal != null) {
                        info.compileSdk = parseApi(numVal);
                    } else if (stringVal != null) {
                        info.compileSdk = parseApi(stringVal.replaceAll("[^0-9]", ""));
                    }
                    break;
                case "minSdk":
                case "minSdkVersion":
                    if (numVal != null) {
                        info.minSdk = parseApi(numVal);
                    } else if (stringVal != null) {
                        info.minSdk = parseApi(stringVal.replaceAll("[^0-9]", ""));
                    }
                    break;
                case "targetSdk":
                case "targetSdkVersion":
                    if (numVal != null) {
                        info.targetSdk = parseApi(numVal);
                    } else if (stringVal != null) {
                        info.targetSdk = parseApi(stringVal.replaceAll("[^0-9]", ""));
                    }
                    break;
                case "applicationId":
                case "applicationIdSuffix":
                    if (stringVal != null) {
                        if ("applicationIdSuffix".equals(key)) {
                            info.applicationId += stringVal;
                        } else {
                            info.applicationId = stringVal;
                        }
                    }
                    break;
                case "namespace":
                    if (stringVal != null) {
                        info.namespace = stringVal;
                    }
                    break;
                case "versionCode":
                    if (numVal != null) {
                        info.versionCode = parseInt(numVal);
                    }
                    break;
                case "versionName":
                    if (stringVal != null) {
                        info.versionName = stringVal;
                    }
                    break;
                case "srcDir":
                case "srcDirs":
                    if (stringVal != null && androidBlock) {
                        info.sourceDir = stringVal;
                    }
                    break;
                default:
                    break;
            }
        }
    }

    private static void applyCalls(String text, ProjectInfo info) {
        Matcher stringCalls = FUNCTION_CALL.matcher(text);
        while (stringCalls.find()) {
            String fn = stringCalls.group(1);
            String arg = stringCalls.group(2);
            if (fn.endsWith("compileSdkVersion") || fn.endsWith("compileSdk")) {
                info.compileSdk = parseApi(arg.replaceAll("[^0-9]", ""));
            } else if (fn.endsWith("minSdkVersion") || fn.endsWith("minSdk")) {
                info.minSdk = parseApi(arg.replaceAll("[^0-9]", ""));
            } else if (fn.endsWith("targetSdkVersion") || fn.endsWith("targetSdk")) {
                info.targetSdk = parseApi(arg.replaceAll("[^0-9]", ""));
            } else if (fn.endsWith("applicationId")) {
                info.applicationId = arg;
            } else if (fn.endsWith("versionName")) {
                info.versionName = arg;
            }
        }
        Matcher numCalls = NUMBER_IN_CALL.matcher(text);
        while (numCalls.find()) {
            String fn = numCalls.group(1);
            String arg = numCalls.group(2);
            if (fn.endsWith("versionCode")) {
                info.versionCode = parseInt(arg);
            } else if (fn.endsWith("compileSdkVersion") || fn.endsWith("compileSdk")) {
                info.compileSdk = parseApi(arg);
            } else if (fn.endsWith("minSdkVersion") || fn.endsWith("minSdk")) {
                info.minSdk = parseApi(arg);
            } else if (fn.endsWith("targetSdkVersion") || fn.endsWith("targetSdk")) {
                info.targetSdk = parseApi(arg);
            }
        }
    }

    private static void warnUnsupported(String text, String source, ProjectInfo info) {
        if (Pattern.compile("\\bincludeBuild\\s*\\(|\\bcompositeBuild\\b|\\bbuildSrc\\b")
                .matcher(text).find()) {
            noteOnce(info, source + ": composite builds / buildSrc are not executed");
        }
        if (Pattern.compile("\\bgradle\\.task\\(|\\btasks\\.register\\(|\\btasks\\.withType\\(")
                .matcher(text).find()) {
            noteOnce(info, source + ": custom Gradle tasks are not executed");
        }
        if (Pattern.compile("\\bmaven\\s*\\{|\\bgoogle\\s*\\{|\\bmavenCentral\\s*\\(")
                .matcher(text).find()) {
            noteOnce(info, source + ": Gradle repositories are not used to resolve dependencies");
        }
    }

    private static void noteOnce(ProjectInfo info, String message) {
        if (!info.unsupportedFeatures.contains(message)) {
            info.unsupportedFeatures.add(message);
        }
    }

    private static String stripComments(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean inString = false;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : 0;
            if (inString) {
                out.append(c);
                if (c == '\\' && i + 1 < text.length()) {
                    out.append(next);
                    i++;
                } else if (c == quote) {
                    inString = false;
                }
                continue;
            }
            if (c == '\'' || c == '"') {
                inString = true;
                quote = c;
                out.append(c);
                continue;
            }
            if (c == '/' && next == '/') {
                while (i < text.length() && text.charAt(i) != '\n') {
                    i++;
                }
                if (i < text.length()) {
                    out.append('\n');
                }
                continue;
            }
            if (c == '/' && next == '*') {
                i += 2;
                while (i + 1 < text.length() &&
                        !(text.charAt(i) == '*' && text.charAt(i + 1) == '/')) {
                    if (text.charAt(i) == '\n') {
                        out.append('\n');
                    }
                    i++;
                }
                i++;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    private static int parseApi(String value) {
        int parsed = parseInt(value);
        return parsed > 0 ? parsed : IdePreferences.DEFAULT_SDK;
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static File firstExisting(File dir, String... names) {
        for (String name : names) {
            File f = new File(dir, name);
            if (f.isFile()) {
                return f;
            }
        }
        return null;
    }

    private static List<File> findModuleBuildScripts(File root) {
        List<File> result = new ArrayList<>();
        File[] children = root.listFiles();
        if (children == null) {
            return result;
        }
        for (File child : children) {
            if (!child.isDirectory() || child.getName().startsWith(".")) {
                continue;
            }
            File build = firstExisting(child, "build.gradle.kts", "build.gradle");
            if (build != null) {
                result.add(build);
            }
        }
        return result;
    }

    private static File chooseAppModule(File root, List<File> builds) {
        for (File build : builds) {
            File manifest = new File(build.getParentFile(), "src/main/AndroidManifest.xml");
            if (manifest.isFile()) {
                return build;
            }
        }
        return builds.isEmpty() ? null : builds.get(0);
    }

    private static String relativize(File root, File file) {
        String rootPath = root.getAbsolutePath();
        String path = file.getAbsolutePath();
        return path.startsWith(rootPath) ? path.substring(rootPath.length()).replaceFirst("^/+", "")
                : path;
    }

    private static String joinPath(String base, String suffix) {
        if (base == null || base.isEmpty() || ".".equals(base)) {
            return suffix;
        }
        return base.replaceAll("^/+|/+$", "") + "/" + suffix;
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    /** Human-readable summary used in project settings and build logs. */
    public static String formatSummary(ProjectInfo info) {
        return String.format(Locale.US,
                "applicationId=%s\ncompileSdk=%d\nminSdk=%d\ntargetSdk=%d\n" +
                "versionCode=%d\nversionName=%s\ndependencies=%d\nunsupported=%d",
                info.getEffectiveApplicationId(), info.compileSdk, info.minSdk,
                info.targetSdk, info.versionCode, info.versionName,
                info.dependencies.size(), info.unsupportedFeatures.size());
    }
}
