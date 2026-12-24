package com.androidide.project;

import com.androidide.core.ProjectInfo;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.*;

public class ProjectScannerTest {

    @Test
    public void detectsAndroidProjectAndClassifiesFiles() throws Exception {
        File root = Files.createTempDirectory("androidide-scanner-test").toFile();
        try {
            File src = new File(root, "app/src/main/java/com/example");
            assertTrue(src.mkdirs());
            File manifest = new File(root, "app/src/main/AndroidManifest.xml");
            Files.write(manifest.toPath(), "<manifest/>".getBytes(StandardCharsets.UTF_8));
            File java = new File(src, "MainActivity.java");
            Files.write(java.toPath(), "class MainActivity {}".getBytes(StandardCharsets.UTF_8));
            File binary = new File(src, "icon.png");
            Files.write(binary.toPath(), new byte[]{1, 2, 3});

            assertTrue(ProjectScanner.isAndroidProject(root));
            assertEquals("java", ProjectScanner.languageForFile(java));
            assertEquals("xml", ProjectScanner.languageForFile(manifest));
            assertEquals("text", ProjectScanner.languageForFile(binary));

            ProjectInfo info = GradleConfigParser.parse(root);
            info.sourceDir = "app/src/main/java";
            List<File> sources = ProjectScanner.listJavaSources(root, info);
            assertEquals(1, sources.size());
            assertEquals(java.getAbsolutePath(), sources.get(0).getAbsolutePath());
            assertEquals("app/src/main/java/com/example/MainActivity.java",
                    ProjectScanner.relativePath(root, java));
        } finally {
            com.androidide.core.SdkManager.deleteRecursively(root);
        }
    }

    @Test
    public void createsTemplateProject() throws Exception {
        File parent = Files.createTempDirectory("androidide-template-test").toFile();
        try {
            File project = ProjectTemplateGenerator.createProject(
                    parent, "DemoApp", "com.example.demo", 26, 30);
            assertTrue(ProjectScanner.isAndroidProject(project));
            ProjectInfo info = GradleConfigParser.parse(project);
            assertEquals("DemoApp", info.name);
            assertEquals("com.example.demo", info.applicationId);
            assertEquals(30, info.compileSdk);
            assertEquals(26, info.minSdk);
            assertTrue(ProjectScanner.listJavaSources(project, info).size() >= 1);
            assertEquals("com.example.myapp",
                    GradleConfigParser.parseText(null, null, null,
                            "android { defaultConfig { applicationId 'com.example.myapp' } }")
                            .applicationId);
        } finally {
            com.androidide.core.SdkManager.deleteRecursively(parent);
        }
    }
}
