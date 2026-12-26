package com.androidide.core;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Downloads and manages Android platform android.jar files on demand.
 * Setup only installs SDK 30; other platforms are fetched when a project needs them.
 */
public final class SdkManager {

    /** APIs whose android.jar is published as platform-30_r03.zip etc. */
    private static final int MIN_PLATFORM_API = 21;
    private static final int MAX_PLATFORM_API = 35;

    public interface ProgressListener {
        void onProgress(String message, int percent);

        default void onDownloadProgress(long downloadedBytes, long totalBytes) {
        }
    }

    private SdkManager() {
    }

    public static boolean isPlatformInstalled(int api) {
        File jar = Environment.getAndroidJar(api);
        return jar.isFile() && jar.length() > 1024;
    }

    public static List<Integer> getInstalledPlatforms() {
        File dir = Environment.getPlatformsDir();
        File[] children = dir.listFiles();
        if (children == null) {
            return Collections.emptyList();
        }
        List<Integer> result = new ArrayList<>();
        for (File child : children) {
            String name = child.getName();
            if (child.isDirectory() && name.startsWith("android-")) {
                try {
                    result.add(Integer.parseInt(name.substring("android-".length())));
                } catch (NumberFormatException ignored) {
                    // Ignore unrelated directories.
                }
            }
        }
        Collections.sort(result);
        return result;
    }

    public static List<Integer> getAvailablePlatforms() {
        List<Integer> result = new ArrayList<>();
        for (int api = MIN_PLATFORM_API; api <= MAX_PLATFORM_API; api++) {
            result.add(api);
        }
        return result;
    }

    /** URL of the official platform zip for the given API level. */
    public static String getPlatformUrl(int api) {
        String revision = platformRevision(api);
        return IdePreferences.getSdkRepoBase() + "/platform-" + api + "_" + revision + ".zip";
    }

    static String platformRevision(int api) {
        switch (api) {
            case 21: return "r03";
            case 22: return "r02";
            case 23: return "r03";
            case 24: return "r02";
            case 25: return "r02";
            case 26: return "r02";
            case 27: return "r02";
            case 28: return "r06";
            case 29: return "r05";
            case 30: return "r03";
            case 31: return "r03";
            case 32: return "r03";
            case 33: return "r03";
            case 34: return "r03";
            case 35: return "r01";
            default: return "r01";
        }
    }

    /**
     * Ensures android.jar for {@code api} exists. Downloads only the platform zip
     * (typically ~60 MB) and extracts android.jar, discarding the rest.
     */
    public static File ensurePlatform(int api, ProgressListener listener) throws IOException {
        if (isPlatformInstalled(api)) {
            return Environment.getAndroidJar(api);
        }
        if (api < MIN_PLATFORM_API || api > MAX_PLATFORM_API) {
            throw new IOException(String.format(Locale.US,
                    "Android platform %d is not supported (supported: %d-%d)",
                    api, MIN_PLATFORM_API, MAX_PLATFORM_API));
        }
        File platformDir = Environment.getPlatformDir(api);
        if (!platformDir.exists() && !platformDir.mkdirs()) {
            throw new IOException("Cannot create " + platformDir);
        }
        File zipFile = new File(Environment.getCacheDir(), "platform-" + api + ".zip");
        notify(listener, "Downloading Android SDK " + api + " platform...", 0);
        download(getPlatformUrl(api), zipFile, listener, 80);

        File extracted = new File(Environment.getCacheDir(), "platform-" + api);
        deleteRecursively(extracted);
        if (!extracted.mkdirs()) {
            throw new IOException("Cannot create " + extracted);
        }
        notify(listener, "Extracting android.jar...", 90);
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(zipFile)) {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                java.util.zip.ZipEntry entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().endsWith("/android.jar")) {
                    continue;
                }
                File out = new File(extracted, "android.jar");
                try (InputStream in = zip.getInputStream(entry);
                     FileOutputStream outStream = new FileOutputStream(out)) {
                    copy(in, outStream);
                }
                File target = Environment.getAndroidJar(api);
                if (!out.renameTo(target)) {
                    java.nio.file.Files.move(out.toPath(), target.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                zipFile.delete();
                deleteRecursively(extracted);
                notify(listener, "Android SDK " + api + " ready", 100);
                return target;
            }
        } finally {
            deleteRecursively(extracted);
        }
        zipFile.delete();
        throw new IOException("android.jar was not found in platform-" + api + " archive");
    }

    public static void deletePlatform(int api) {
        if (api == IdePreferences.getDefaultSdk()) {
            throw new IllegalStateException("The default SDK 30 platform cannot be removed");
        }
        deleteRecursively(Environment.getPlatformDir(api));
    }

    private static void download(String urlString, File target, ProgressListener listener,
                                 int maxPercent) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlString).openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(60000);
        connection.setInstanceFollowRedirects(true);
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("Download failed (HTTP " + code + "): " + urlString);
            }
            long total = connection.getContentLengthLong();
            long downloaded = 0;
            try (InputStream in = new BufferedInputStream(connection.getInputStream());
                 FileOutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[65536];
                int read;
                int lastPercent = -1;
                long lastNotifyTime = 0;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    downloaded += read;
                    if (listener != null) {
                        long now = System.currentTimeMillis();
                        if (total > 0) {
                            int percent = (int) Math.min(maxPercent, downloaded * maxPercent / total);
                            if (percent != lastPercent || now - lastNotifyTime >= 200) {
                                lastPercent = percent;
                                lastNotifyTime = now;
                                listener.onDownloadProgress(downloaded, total);
                                notify(listener, "Downloading platform (" + (downloaded / 1048576)
                                        + " / " + (total / 1048576) + " MB)", percent);
                            }
                        } else if (now - lastNotifyTime >= 200) {
                            lastNotifyTime = now;
                            listener.onDownloadProgress(downloaded, -1);
                            notify(listener, "Downloading platform (" + (downloaded / 1048576)
                                    + " MB)", 0);
                        }
                    }
                }
                if (listener != null && total > 0) {
                    listener.onDownloadProgress(downloaded, total);
                    notify(listener, "Downloading platform (" + (downloaded / 1048576)
                            + " / " + (total / 1048576) + " MB)", maxPercent);
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    private static void copy(InputStream in, FileOutputStream out) throws IOException {
        byte[] buffer = new byte[65536];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }

    private static void notify(ProgressListener listener, String message, int percent) {
        if (listener != null) {
            listener.onProgress(message, percent);
        }
    }

    public static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        if (!file.delete() && file.exists()) {
            file.deleteOnExit();
        }
    }

    /** Parses an installed platform directory or jar name into an API level. */
    public static int parseApiLevel(String name) {
        if (name == null) {
            return -1;
        }
        String digits = name.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static List<String> getSdkToolNames() {
        return Arrays.asList("aapt2", "d8", "apksigner", "zipalign", "javac");
    }
}
