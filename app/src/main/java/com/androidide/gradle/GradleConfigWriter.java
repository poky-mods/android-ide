package com.androidide.gradle;

import com.androidide.storage.VirtualFile;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * In-place updater for scalar fields in Kotlin DSL or Groovy Gradle scripts.
 * <p>
 * Pure text editing: never executes Gradle or any build tool.
 */
public final class GradleConfigWriter {

    private GradleConfigWriter() {}

    /** Applies non-empty fields from {@code changes} to {@code scriptFile}. */
    public static boolean update(VirtualFile scriptFile, GradleConfig changes) throws IOException {
        if (scriptFile == null || changes == null) return false;
        String original = scriptFile.readText();
        String updated = updateText(original, changes);
        if (updated.equals(original)) return false;
        scriptFile.writeText(updated);
        return true;
    }

    public static String updateText(String script, GradleConfig changes) {
        if (script == null) return "";
        String result = script;

        result = replaceStringField(result, "applicationId", changes.getApplicationId());
        result = replaceStringField(result, "namespace", changes.getNamespace());
        result = replaceStringField(result, "versionName", changes.getVersionName());

        result = replaceIntField(result, "compileSdk", changes.getCompileSdk());
        result = replaceIntField(result, "compileSdkVersion", changes.getCompileSdk());
        result = replaceIntField(result, "minSdk", changes.getMinSdk());
        result = replaceIntField(result, "minSdkVersion", changes.getMinSdk());
        result = replaceIntField(result, "targetSdk", changes.getTargetSdk());
        result = replaceIntField(result, "targetSdkVersion", changes.getTargetSdk());
        result = replaceIntField(result, "versionCode", changes.getVersionCode());
        return result;
    }

    private static String replaceStringField(String script, String key, String value) {
        if (value == null || value.isEmpty()) return script;
        Pattern p = Pattern.compile(
                "(?m)^([ \\t]*(?:\\b" + Pattern.quote(key)
                        + "\\s*=\\s*|\\b" + Pattern.quote(key)
                        + "\\s*\\())([\"'])[^\"']*\\2(.*)$");
        Matcher m = p.matcher(script);
        if (m.find()) {
            String quote = m.group(2);
            String escaped = value.replace("\\", "\\\\").replace(quote, "\\" + quote);
            return m.replaceFirst(Matcher.quoteReplacement(m.group(1) + quote + escaped + quote + m.group(3)));
        }
        return script;
    }

    private static String replaceIntField(String script, String key, int value) {
        if (value <= 0) return script;
        Pattern p = Pattern.compile(
                "(?m)^([ \\t]*\\b" + Pattern.quote(key)
                        + "\\s*(?:=\\s*|\\()?)(\\d+)(.*)$");
        Matcher m = p.matcher(script);
        if (m.find()) {
            return m.replaceFirst(Matcher.quoteReplacement(m.group(1) + value + m.group(3)));
        }
        return script;
    }
}
