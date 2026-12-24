package com.androidide.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Runs background IDE work and delivers results on the main thread. */
public final class TaskRunner {

    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private TaskRunner() {
    }

    public interface BackgroundTask<T> {
        T run() throws Exception;
    }

    public interface ResultCallback<T> {
        void onSuccess(T result);
        void onError(Throwable error);
    }

    public static <T> Future<?> run(BackgroundTask<T> task, ResultCallback<T> callback) {
        return POOL.submit(() -> {
            try {
                T result = task.run();
                if (callback != null) {
                    MAIN.post(() -> callback.onSuccess(result));
                }
            } catch (Throwable error) {
                if (callback != null) {
                    MAIN.post(() -> callback.onError(error));
                }
            }
        });
    }

    public static void runAsync(Runnable task) {
        POOL.execute(task);
    }

    public static void onMain(Runnable action) {
        MAIN.post(action);
    }

    public static void onMainDelayed(Runnable action, long delayMillis) {
        MAIN.postDelayed(action, delayMillis);
    }
}
