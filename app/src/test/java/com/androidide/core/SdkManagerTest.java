package com.androidide.core;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class SdkManagerTest {

    @Test
    public void platformUrlUsesOfficialRepositoryAndRevision() {
        assertEquals("https://dl.google.com/android/repository/platform-30_r03.zip",
                SdkManager.getPlatformUrl(30));
        assertEquals("https://dl.google.com/android/repository/platform-35_r01.zip",
                SdkManager.getPlatformUrl(35));
    }

    @Test
    public void parseApiLevelHandlesDirectoryAndJarNames() {
        assertEquals(30, SdkManager.parseApiLevel("android-30"));
        assertEquals(33, SdkManager.parseApiLevel("android.jar-33"));
        assertEquals(-1, SdkManager.parseApiLevel("tools"));
    }

    @Test
    public void availablePlatformsCover21Through35() {
        List<Integer> platforms = SdkManager.getAvailablePlatforms();
        assertEquals(15, platforms.size());
        assertEquals(Integer.valueOf(21), platforms.get(0));
        assertEquals(Integer.valueOf(35), platforms.get(platforms.size() - 1));
        assertTrue(platforms.contains(IdePreferences.DEFAULT_SDK));
        assertEquals(Arrays.asList("aapt2", "d8", "apksigner", "zipalign", "javac"),
                SdkManager.getSdkToolNames());
    }
}
