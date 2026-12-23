package com.androidide.templates;

/** Parameters used to generate a new Java-first Android project. */
public final class ProjectSpec {

    private final String name;
    private final String applicationId;
    private final String packageName;
    private final int minSdk;
    private final int compileSdk;
    private final int targetSdk;
    private final int versionCode;
    private final String versionName;

    public ProjectSpec(String name, String applicationId, String packageName,
                       int minSdk, int compileSdk, int targetSdk,
                       int versionCode, String versionName) {
        this.name = name;
        this.applicationId = applicationId;
        this.packageName = packageName;
        this.minSdk = minSdk;
        this.compileSdk = compileSdk;
        this.targetSdk = targetSdk;
        this.versionCode = versionCode;
        this.versionName = versionName;
    }

    public String getName() { return name; }
    public String getApplicationId() { return applicationId; }
    public String getPackageName() { return packageName; }
    public int getMinSdk() { return minSdk; }
    public int getCompileSdk() { return compileSdk; }
    public int getTargetSdk() { return targetSdk; }
    public int getVersionCode() { return versionCode; }
    public String getVersionName() { return versionName; }
}
