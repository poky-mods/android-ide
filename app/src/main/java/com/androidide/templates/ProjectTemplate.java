package com.androidide.templates;

import com.androidide.storage.VirtualFile;

import java.io.IOException;

/**
 * Base for Java-first Android project generators.
 * <p>
 * Every template produces a complete Gradle Kotlin DSL project with Java sources,
 * Android resources, manifest, and project/module configuration files. Templates
 * write text only; they never compile or execute Gradle on the device.
 */
public abstract class ProjectTemplate {

    public abstract String getId();

    public abstract String getTitle();

    public abstract String getDescription();

    public final void generate(VirtualFile projectRoot, ProjectSpec spec) throws IOException {
        writeCommon(projectRoot, spec);
        writeFile(projectRoot,
                "app/src/main/java/" + javaPackage(spec.getPackageName()) + "/MainActivity.java",
                mainActivity(spec));
        writeFile(projectRoot, "app/src/main/res/layout/activity_main.xml", mainLayout(spec));
        writeExtra(projectRoot, spec);
    }

    protected abstract String manifest(ProjectSpec spec);

    protected abstract String mainActivity(ProjectSpec spec);

    protected abstract String mainLayout(ProjectSpec spec);

    /** Override to add template-specific Java classes, layouts, menus or resources. */
    protected void writeExtra(VirtualFile root, ProjectSpec spec) throws IOException {}

    protected final void writeCommon(VirtualFile root, ProjectSpec spec) throws IOException {
        writeFile(root, "settings.gradle.kts", apply(SETTINGS_KTS, spec));
        writeFile(root, "build.gradle.kts", ROOT_BUILD_KTS);
        writeFile(root, "gradle.properties", GRADLE_PROPERTIES);
        writeFile(root, ".gitignore", GITIGNORE);
        writeFile(root, "app/build.gradle.kts", apply(APP_BUILD_KTS, spec));
        writeFile(root, "app/proguard-rules.pro", PROGUARD);
        writeFile(root, "app/src/main/AndroidManifest.xml", manifest(spec));
        writeFile(root, "app/src/main/res/values/strings.xml", apply(STRINGS_XML, spec));
        writeFile(root, "app/src/main/res/values/colors.xml", COLORS_XML);
        writeFile(root, "app/src/main/res/values/themes.xml", THEMES_XML);
        writeFile(root, "app/src/main/res/drawable/ic_launcher_background.xml",
                LAUNCHER_BG_XML);
        writeFile(root, "app/src/main/res/drawable/ic_launcher_foreground.xml",
                LAUNCHER_FG_XML);
        writeFile(root, "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml", LAUNCHER_XML);
        writeFile(root, "app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml", LAUNCHER_XML);
    }

    protected final void writeFile(VirtualFile root, String relativePath, String content)
            throws IOException {
        String[] parts = relativePath.split("/");
        VirtualFile current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            VirtualFile next = current.findChildOrNull(parts[i]);
            if (next == null || !next.isDirectory()) {
                next = current.createChild(parts[i], true);
            }
            current = next;
        }
        String fileName = parts[parts.length - 1];
        VirtualFile file = current.findChildOrNull(fileName);
        if (file == null) file = current.createChild(fileName, false);
        file.writeText(content);
    }

    protected static String javaPackage(String pkg) {
        return pkg.replace('.', '/');
    }

    protected static String apply(String text, ProjectSpec spec) {
        return text.replace("{{PACKAGE}}", spec.getPackageName())
                .replace("{{APP_ID}}", spec.getApplicationId())
                .replace("{{APP_NAME}}", spec.getName())
                .replace("{{APP_NAME_XML}}", escapeXml(spec.getName()))
                .replace("{{THEME_NAME}}", themeName(spec))
                .replace("{{MIN_SDK}}", String.valueOf(spec.getMinSdk()))
                .replace("{{COMPILE_SDK}}", String.valueOf(spec.getCompileSdk()))
                .replace("{{TARGET_SDK}}", String.valueOf(spec.getTargetSdk()))
                .replace("{{VERSION_CODE}}", String.valueOf(spec.getVersionCode()))
                .replace("{{VERSION_NAME}}", spec.getVersionName());
    }

    protected static String themeName(ProjectSpec spec) {
        String cleaned = spec.getName().replaceAll("[^A-Za-z0-9_]", "");
        return cleaned.isEmpty() || Character.isDigit(cleaned.charAt(0))
                ? "App" + cleaned : cleaned;
    }

    protected static String escapeXml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static final String SETTINGS_KTS =
            "pluginManagement {\n"
            + "    repositories {\n"
            + "        google()\n"
            + "        mavenCentral()\n"
            + "        gradlePluginPortal()\n"
            + "    }\n"
            + "}\n"
            + "\n"
            + "dependencyResolutionManagement {\n"
            + "    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)\n"
            + "    repositories {\n"
            + "        google()\n"
            + "        mavenCentral()\n"
            + "    }\n"
            + "}\n"
            + "\n"
            + "rootProject.name = \"{{APP_NAME}}\"\n"
            + "include(\":app\")\n";

    private static final String ROOT_BUILD_KTS =
            "plugins {\n"
            + "    id(\"com.android.application\") version \"8.7.3\" apply false\n"
            + "}\n";

    private static final String GRADLE_PROPERTIES =
            "org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8\n"
            + "android.useAndroidX=true\n"
            + "android.nonTransitiveRClass=true\n";

    private static final String APP_BUILD_KTS =
            "plugins {\n"
            + "    id(\"com.android.application\")\n"
            + "}\n"
            + "\n"
            + "android {\n"
            + "    namespace = \"{{PACKAGE}}\"\n"
            + "    compileSdk = {{COMPILE_SDK}}\n"
            + "\n"
            + "    defaultConfig {\n"
            + "        applicationId = \"{{APP_ID}}\"\n"
            + "        minSdk = {{MIN_SDK}}\n"
            + "        targetSdk = {{TARGET_SDK}}\n"
            + "        versionCode = {{VERSION_CODE}}\n"
            + "        versionName = \"{{VERSION_NAME}}\"\n"
            + "    }\n"
            + "\n"
            + "    buildTypes {\n"
            + "        release {\n"
            + "            isMinifyEnabled = false\n"
            + "            proguardFiles(\n"
            + "                getDefaultProguardFile(\"proguard-android-optimize.txt\"),\n"
            + "                \"proguard-rules.pro\"\n"
            + "            )\n"
            + "        }\n"
            + "    }\n"
            + "\n"
            + "    compileOptions {\n"
            + "        sourceCompatibility = JavaVersion.VERSION_17\n"
            + "        targetCompatibility = JavaVersion.VERSION_17\n"
            + "    }\n"
            + "}\n"
            + "\n"
            + "dependencies {\n"
            + "    implementation(\"androidx.appcompat:appcompat:1.7.0\")\n"
            + "    implementation(\"com.google.android.material:material:1.12.0\")\n"
            + "    implementation(\"androidx.constraintlayout:constraintlayout:2.2.0\")\n"
            + "}\n";

    private static final String PROGUARD =
            "# Add project-specific ProGuard rules here.\n";

    private static final String GITIGNORE =
            "*.iml\n.gradle/\n/local.properties\n/.idea/\n/build\n/app/build\n";

    private static final String STRINGS_XML =
            "<resources>\n"
            + "    <string name=\"app_name\">{{APP_NAME_XML}}</string>\n"
            + "</resources>\n";

    private static final String COLORS_XML =
            "<resources>\n"
            + "    <color name=\"primary\">#2563EB</color>\n"
            + "    <color name=\"primary_dark\">#1E3A8A</color>\n"
            + "    <color name=\"accent\">#60A5FA</color>\n"
            + "</resources>\n";

    private static final String THEMES_XML =
            "<resources xmlns:tools=\"http://schemas.android.com/tools\">\n"
            + "    <style name=\"Theme.{{THEME_NAME}}\" parent=\"Theme.Material3.DayNight.NoActionBar\">\n"
            + "        <item name=\"colorPrimary\">@color/primary</item>\n"
            + "        <item name=\"android:statusBarColor\" tools:targetApi=\"l\">@color/primary_dark</item>\n"
            + "    </style>\n"
            + "</resources>\n";

    private static final String LAUNCHER_BG_XML =
            "<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    android:width=\"108dp\" android:height=\"108dp\"\n"
            + "    android:viewportWidth=\"108\" android:viewportHeight=\"108\">\n"
            + "    <path android:fillColor=\"#2563EB\" android:pathData=\"M0,0h108v108h-108z\" />\n"
            + "</vector>\n";

    private static final String LAUNCHER_FG_XML =
            "<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    android:width=\"108dp\" android:height=\"108dp\"\n"
            + "    android:viewportWidth=\"108\" android:viewportHeight=\"108\">\n"
            + "    <path android:fillColor=\"#FFFFFF\"\n"
            + "        android:pathData=\"M38,36 L22,54 L38,72 L44,66 L33,54 L44,42 Z\" />\n"
            + "    <path android:fillColor=\"#FFFFFF\"\n"
            + "        android:pathData=\"M70,36 L86,54 L70,72 L64,66 L75,54 L64,42 Z\" />\n"
            + "</vector>\n";

    private static final String LAUNCHER_XML =
            "<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
            + "    <background android:drawable=\"@drawable/ic_launcher_background\" />\n"
            + "    <foreground android:drawable=\"@drawable/ic_launcher_foreground\" />\n"
            + "</adaptive-icon>\n";
}
