package com.androidide.compiler;

import com.androidide.core.ProjectInfo;
import com.androidide.util.BuildLog;
import com.androidide.util.TaskRunner;

import java.io.File;

/**
 * Extension point for the non-Gradle compilation pipeline.
 * Phase 2 provides the service contract and UI hooks; the aapt2 -> javac ->
 * DEX -> APK -> sign -> install implementation is added in the next phase.
 */
public final class BuildService {

    public interface BuildCallback {
        void onStarted();
        void onLog(String line);
        void onFinished(boolean success, BuildLog log);
    }

    public interface BuildTask {
        /** @return the generated APK, or null if the build failed. */
        File execute(ProjectInfo info, String variant, BuildLog log) throws Exception;
    }

    private static BuildTask implementation;

    public static void setImplementation(BuildTask task) {
        implementation = task;
    }

    public static BuildTask getImplementation() {
        return implementation;
    }

    public static void build(File projectRoot, String variant, BuildCallback callback) {
        BuildLog log = new BuildLog();
        if (callback != null) {
            callback.onStarted();
        }
        TaskRunner.run(() -> {
            log.info("Loading project configuration: " + projectRoot.getAbsolutePath());
            ProjectInfo info = com.androidide.project.GradleConfigParser.parse(projectRoot);
            log.info("applicationId: " + info.getEffectiveApplicationId());
            log.info("compileSdk: " + info.compileSdk + ", minSdk: " + info.minSdk
                    + ", targetSdk: " + info.targetSdk + ", variant: " + variant
                    + ", buildTools: " + com.androidide.core.IdePreferences.getBuildToolsVersion());
            for (String warning : info.unsupportedFeatures) {
                log.warning("Gradle config: " + warning);
            }
            if (implementation == null) {
                log.warning("Non-Gradle build pipeline is not attached yet (Phase 2 UI/editor crossover).");
                log.info("Configuration parsed successfully; compilation will be enabled in the next phase.");
                return null;
            }
            return implementation.execute(info, variant, log);
        }, new TaskRunner.ResultCallback<File>() {
            @Override
            public void onSuccess(File apk) {
                if (apk != null && apk.isFile()) {
                    log.success("APK generated: " + apk.getAbsolutePath());
                }
                if (callback != null) {
                    callback.onFinished(!log.hasErrors() && apk != null, log);
                }
            }

            @Override
            public void onError(Throwable error) {
                log.error(error.getMessage() == null ? error.toString() : error.getMessage());
                if (callback != null) {
                    callback.onFinished(false, log);
                }
            }
        });
    }
}
