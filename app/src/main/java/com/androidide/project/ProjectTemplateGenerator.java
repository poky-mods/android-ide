package com.androidide.project;

import com.androidide.core.IdePreferences;
import com.androidide.util.FileIO;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** Generates a minimal Java-first Android project compatible with Gradle DSL parsing. */
public final class ProjectTemplateGenerator {

    private ProjectTemplateGenerator() {
    }

    public static File createProject(File parent, String name, String packageName,
                                     int minSdk, int targetSdk) throws IOException {
        if (name == null || !name.matches("[A-Za-z][A-Za-z0-9_-]*")) {
            throw new IOException("Invalid project name: " + name);
        }
        if (packageName == null || !packageName.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) {
            throw new IOException("Invalid package name: " + packageName);
        }
        File root = new File(parent, name);
        if (root.exists()) {
            throw new IOException("A project named " + name + " already exists");
        }
        if (com.itsaky.androidide.app.BaseApplication.isInitialized()) {
            File created = createFromReferenceTemplate(parent, name, packageName, minSdk, targetSdk);
            if (created != null) {
                return created;
            }
        }
        String pkgPath = packageName.replace('.', '/');
        File src = new File(root, "src/main/java/" + pkgPath);
        File resLayout = new File(root, "src/main/res/layout");
        File resValues = new File(root, "src/main/res/values");
        File resMipmap = new File(root, "src/main/res/mipmap-anydpi-v26");
        File assets = new File(root, "src/main/assets");

        FileIO.write(new File(root, "settings.gradle.kts"),
                "pluginManagement {\n" +
                "    repositories { google(); mavenCentral() }\n" +
                "}\n" +
                "dependencyResolutionManagement {\n" +
                "    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)\n" +
                "    repositories { google(); mavenCentral() }\n" +
                "}\n" +
                "rootProject.name = \"" + name + "\"\n" +
                "include(\":app\")\n");

        FileIO.write(new File(root, "build.gradle.kts"),
                "plugins {\n" +
                "    id(\"com.android.application\") version \"8.7.3\" apply false\n" +
                "}\n");

        FileIO.write(new File(root, "gradle.properties"),
                "org.gradle.jvmargs=-Xmx2048m\n" +
                "android.useAndroidX=true\n" +
                "android.nonTransitiveRClass=true\n");

        FileIO.write(new File(root, "app/build.gradle.kts"),
                "plugins {\n" +
                "    id(\"com.android.application\")\n" +
                "}\n\n" +
                "android {\n" +
                "    namespace = \"" + packageName + "\"\n" +
                "    compileSdk = " + targetSdk + "\n\n" +
                "    defaultConfig {\n" +
                "        applicationId = \"" + packageName + "\"\n" +
                "        minSdk = " + minSdk + "\n" +
                "        targetSdk = " + targetSdk + "\n" +
                "        versionCode = 1\n" +
                "        versionName = \"1.0\"\n" +
                "    }\n" +
                "}\n\n" +
                "dependencies {\n" +
                "    implementation(\"androidx.appcompat:appcompat:1.7.0\")\n" +
                "    implementation(\"com.google.android.material:material:1.12.0\")\n" +
                "}\n");

        FileIO.write(new File(root, "app/src/main/AndroidManifest.xml"),
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n\n" +
                "    <application\n" +
                "        android:allowBackup=\"true\"\n" +
                "        android:label=\"@string/app_name\"\n" +
                "        android:theme=\"@style/Theme.AppCompat.DayNight.NoActionBar\"\n" +
                "        android:icon=\"@mipmap/ic_launcher\">\n\n" +
                "        <activity\n" +
                "            android:name=\".MainActivity\"\n" +
                "            android:exported=\"true\">\n" +
                "            <intent-filter>\n" +
                "                <action android:name=\"android.intent.action.MAIN\" />\n" +
                "                <category android:name=\"android.intent.category.LAUNCHER\" />\n" +
                "            </intent-filter>\n" +
                "        </activity>\n" +
                "    </application>\n" +
                "</manifest>\n");

        FileIO.write(new File(src, "MainActivity.java"),
                "package " + packageName + ";\n\n" +
                "import android.app.Activity;\n" +
                "import android.os.Bundle;\n" +
                "import android.widget.TextView;\n\n" +
                "public class MainActivity extends Activity {\n\n" +
                "    @Override\n" +
                "    protected void onCreate(Bundle savedInstanceState) {\n" +
                "        super.onCreate(savedInstanceState);\n" +
                "        TextView view = new TextView(this);\n" +
                "        view.setText(\"Hello from AndroidIDE!\");\n" +
                "        setContentView(view);\n" +
                "    }\n" +
                "}\n");

        FileIO.write(new File(resLayout, "activity_main.xml"),
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n" +
                "    android:layout_width=\"match_parent\"\n" +
                "    android:layout_height=\"match_parent\"\n" +
                "    android:orientation=\"vertical\"\n" +
                "    android:gravity=\"center\">\n\n" +
                "    <TextView\n" +
                "        android:layout_width=\"wrap_content\"\n" +
                "        android:layout_height=\"wrap_content\"\n" +
                "        android:text=\"@string/app_name\" />\n" +
                "</LinearLayout>\n");

        FileIO.write(new File(resValues, "strings.xml"),
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<resources>\n" +
                "    <string name=\"app_name\">" + escapeXml(name) + "</string>\n" +
                "</resources>\n");

        FileIO.write(new File(resMipmap, "ic_launcher.xml"),
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">\n" +
                "    <background android:drawable=\"@android:color/holo_blue_dark\" />\n" +
                "    <foreground android:drawable=\"@android:drawable/ic_dialog_info\" />\n" +
                "</adaptive-icon>\n");

        FileIO.write(new File(assets, "README.txt"),
                "Assets in this directory are packaged into the APK as-is.\n");

        IdePreferences.addRecentProject(root.getAbsolutePath());
        return root;
    }

    /** Executes the reference's Empty Activity template when running on Android. */
    private static File createFromReferenceTemplate(File parent, String name, String packageName,
                                                    int minSdk, int targetSdk) {
        for (com.itsaky.androidide.templates.Template<?> template :
                TemplateProjectCreator.templates()) {
            if (template.getTemplateName() != com.androidide.R.string.template_empty) {
                continue;
            }
            java.util.Map<Integer, Object> values = new java.util.HashMap<>();
            values.put(com.itsaky.androidide.templates.R.string.project_app_name, name);
            values.put(com.itsaky.androidide.templates.R.string.package_name, packageName);
            values.put(com.itsaky.androidide.templates.R.string.wizard_save_location,
                    parent.getAbsolutePath());
            values.put(com.itsaky.androidide.templates.R.string.minimum_sdk,
                    com.itsaky.androidide.templates.Sdk.fromApiLevel(minSdk));
            return TemplateProjectCreator.create(template, values);
        }
        return null;
    }

    private static String escapeXml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    public static String suggestPackage(String name) {
        String clean = name.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "");
        if (clean.isEmpty() || Character.isDigit(clean.charAt(0))) {
            clean = "app" + clean;
        }
        return "com.example." + clean;
    }
}
