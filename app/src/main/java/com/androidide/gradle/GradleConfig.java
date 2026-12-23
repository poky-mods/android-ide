package com.androidide.gradle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Project configuration extracted from Gradle build scripts by static parsing.
 * <p>
 * This is a data model only. Reading or writing these values never executes Gradle
 * or any JDK tool on the device.
 */
public final class GradleConfig {

    public static final String KIND_KTS = "build.gradle.kts";
    public static final String KIND_GROOVY = "build.gradle";

    private String applicationId = "";
    private String namespace = "";
    private int compileSdk = 0;
    private int minSdk = 0;
    private int targetSdk = 0;
    private int versionCode = 0;
    private String versionName = "";
    private String gradleScriptKind = "";
    private final List<String> dependencies = new ArrayList<>();
    private final List<String> resourceConfigurations = new ArrayList<>();
    private final Map<String, List<String>> buildTypes = new LinkedHashMap<>();
    private final Map<String, List<String>> sourceSets = new LinkedHashMap<>();

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String v) { applicationId = nullSafe(v); }

    public String getNamespace() { return namespace; }
    public void setNamespace(String v) { namespace = nullSafe(v); }

    public int getCompileSdk() { return compileSdk; }
    public void setCompileSdk(int v) { compileSdk = v; }

    public int getMinSdk() { return minSdk; }
    public void setMinSdk(int v) { minSdk = v; }

    public int getTargetSdk() { return targetSdk; }
    public void setTargetSdk(int v) { targetSdk = v; }

    public int getVersionCode() { return versionCode; }
    public void setVersionCode(int v) { versionCode = v; }

    public String getVersionName() { return versionName; }
    public void setVersionName(String v) { versionName = nullSafe(v); }

    public String getGradleScriptKind() { return gradleScriptKind; }
    public void setGradleScriptKind(String v) { gradleScriptKind = nullSafe(v); }

    public boolean isKotlinDsl() { return KIND_KTS.equals(gradleScriptKind); }

    public List<String> getDependencies() { return dependencies; }
    public List<String> getResourceConfigurations() { return resourceConfigurations; }
    public Map<String, List<String>> getBuildTypes() { return buildTypes; }
    public Map<String, List<String>> getSourceSets() { return sourceSets; }

    public void apply(GradleConfig other) {
        if (other == null) return;
        applicationId = other.applicationId;
        namespace = other.namespace;
        compileSdk = other.compileSdk;
        minSdk = other.minSdk;
        targetSdk = other.targetSdk;
        versionCode = other.versionCode;
        versionName = other.versionName;
        gradleScriptKind = other.gradleScriptKind;
        dependencies.clear();
        dependencies.addAll(other.dependencies);
        resourceConfigurations.clear();
        resourceConfigurations.addAll(other.resourceConfigurations);
        buildTypes.clear();
        buildTypes.putAll(other.buildTypes);
        sourceSets.clear();
        sourceSets.putAll(other.sourceSets);
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s.trim();
    }
}
