package com.kilnstead.makersweek.utils;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shared application-scoped background executor and main-thread handler.
 * Avoids spawning ad-hoc threads per Activity or leaking Activity references.
 */
public final class AppExecutors {

    private static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "kilnstead-db-worker");
        thread.setDaemon(true);
        return thread;
    });

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private AppExecutors() {
        // Prevent instantiation.
    }

    public static void runOnDbThread(Runnable task) {
        DB_EXECUTOR.execute(task);
    }

    public static void runOnMainThread(Runnable task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
        } else {
            MAIN_HANDLER.post(task);
        }
    }

    public static void postDelayedOnMainThread(Runnable task, long delayMillis) {
        MAIN_HANDLER.postDelayed(task, delayMillis);
    }
}

