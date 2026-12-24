package com.androidide.project;

import com.androidide.core.ProjectInfo;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class GradleConfigParserTest {

    private static final String SETTINGS =
            "rootProject.name = \"MyApp\"\ninclude(\":app\")\n";
    private static final String PROPERTIES =
            "org.gradle.jvmargs=-Xmx2048m\nandroid.useAndroidX=true\n";
    private static final String ROOT_BUILD =
            "plugins { id(\"com.android.application\") version \"8.7.3\" apply false }\n";
    private static final String APP_BUILD =
            "plugins {\n" +
            "    id(\"com.android.application\")\n" +
            "    id(\"org.jetbrains.kotlin.android\")\n" +
            "}\n" +
            "android {\n" +
            "    namespace = \"com.example.myapp\"\n" +
            "    compileSdk = 34\n" +
            "    defaultConfig {\n" +
            "        applicationId = \"com.example.myapp\"\n" +
            "        minSdk = 26\n" +
            "        targetSdk = 34\n" +
            "        versionCode = 7\n" +
            "        versionName = \"2.1\"\n" +
            "    }\n" +
            "    buildTypes {\n" +
            "        release {\n" +
            "            minifyEnabled = true\n" +
            "            proguardFiles(getDefaultProguardFile('proguard-android.txt'))\n" +
            "        }\n" +
            "    }\n" +
            "    externalNativeBuild { cmake { path \"CMakeLists.txt\" } }\n" +
            "}\n" +
            "dependencies {\n" +
            "    implementation 'androidx.appcompat:appcompat:1.7.0'\n" +
            "    implementation 'com.google.android.material:material:1.12.0'\n" +
            "}\n";

    @Test
    public void parsesKotlinDslValues() {
        ProjectInfo info = GradleConfigParser.parseText(
                SETTINGS, PROPERTIES, ROOT_BUILD, APP_BUILD);
        assertEquals("MyApp", info.name);
        assertEquals("com.example.myapp", info.applicationId);
        assertEquals("com.example.myapp", info.namespace);
        assertEquals(34, info.compileSdk);
        assertEquals(26, info.minSdk);
        assertEquals(34, info.targetSdk);
        assertEquals(7, info.versionCode);
        assertEquals("2.1", info.versionName);
        assertEquals(2, info.dependencies.size());
        assertTrue(info.dependencies.contains("androidx.appcompat:appcompat:1.7.0"));
    }

    @Test
    public void reportsUnsupportedFeaturesWithoutFailing() {
        ProjectInfo info = GradleConfigParser.parseText(
                SETTINGS, PROPERTIES, ROOT_BUILD, APP_BUILD);
        assertTrue(info.hasUnsupportedFeatures());
        assertTrue(info.unsupportedFeatures.stream()
                .anyMatch(s -> s.contains("R8/ProGuard")));
        assertTrue(info.unsupportedFeatures.stream()
                .anyMatch(s -> s.contains("Native/CMake")));
        assertTrue(info.unsupportedFeatures.stream()
                .anyMatch(s -> s.contains("Kotlin plugin")));
    }

    @Test
    public void parsesGroovyDslCalls() {
        String groovy = "android {\n" +
                "    compileSdkVersion 33\n" +
                "    defaultConfig {\n" +
                "        applicationId 'com.example.groovy'\n" +
                "        minSdkVersion 24\n" +
                "        targetSdkVersion 33\n" +
                "        versionCode 12\n" +
                "        versionName '1.2.3'\n" +
                "    }\n" +
                "}\n" +
                "dependencies { implementation 'androidx.core:core:1.13.1' }\n";
        ProjectInfo info = GradleConfigParser.parseText(null, null, null, groovy);
        assertEquals("com.example.groovy", info.applicationId);
        assertEquals(33, info.compileSdk);
        assertEquals(24, info.minSdk);
        assertEquals(33, info.targetSdk);
        assertEquals(12, info.versionCode);
        assertEquals("1.2.3", info.versionName);
        assertEquals(1, info.dependencies.size());
    }

    @Test
    public void parsesDirectoryProject() throws Exception {
        File root = Files.createTempDirectory("androidide-parser-test").toFile();
        try {
            Files.write(new File(root, "settings.gradle.kts").toPath(),
                    SETTINGS.getBytes(StandardCharsets.UTF_8));
            File app = new File(root, "app");
            assertTrue(app.mkdirs());
            Files.write(new File(app, "build.gradle.kts").toPath(),
                    APP_BUILD.getBytes(StandardCharsets.UTF_8));
            assertTrue(new File(app, "src/main/AndroidManifest.xml").getParentFile().mkdirs());
            assertTrue(new File(app, "src/main/AndroidManifest.xml").createNewFile());

            ProjectInfo info = GradleConfigParser.parse(root);
            assertEquals("MyApp", info.name);
            assertEquals("com.example.myapp", info.getEffectiveApplicationId());
            assertEquals(34, info.compileSdk);
            assertEquals("app/src/main/AndroidManifest.xml", info.manifestPath);
            assertEquals(3, info.gradleFiles.size());
        } finally {
            com.androidide.core.SdkManager.deleteRecursively(root);
        }
    }
}
