package com.androidide.crash

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.core.content.pm.PackageInfoCompat
import com.github.anrwatchdog.ANRError
import com.github.anrwatchdog.ANRWatchDog
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

/**
 * Global crash funnel: formats a fatal error (uncaught exception or ANR), opens [CrashActivity]
 * with the full report, and tears the process down so the system restarts it on the crash screen
 * instead of showing the default "app keeps stopping" dialog.
 *
 * ANRs are detected by the vendored ANR-WatchDog (`com.github.anrwatchdog`) started from
 * [install]; its listener routes into [handleFatal] so both crash kinds share one report format
 * and one `handling` guard. This is what catches Compose composition/recomposition failures,
 * because those surface as ordinary uncaught exceptions on the main thread. [CrashActivity] keeps
 * a plain XML layout (no Compose) so it can still inflate and render when the UI stack is broken.
 */
object CrashHandler {

    /** Longest report accepted through an Intent extra; well below the Binder transaction cap. */
    private const val MAX_REPORT_CHARS = 100_000

    /** How many recent logcat lines to embed in the report. */
    private const val LOGCAT_LINES = 150

    /** How long the UI thread may be frozen before the watchdog reports an ANR. */
    private const val ANR_TIMEOUT_MS = 5_000

    /** Guards against a second crashing thread starting a second crash screen. */
    private val handling = AtomicBoolean(false)

    /**
     * Installs the uncaught-exception handler and starts the ANR watchdog. Must be called as early
     * as possible in [Application.onCreate] so nothing installed before it can throw uncaught.
     */
    @JvmStatic
    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (!handling.compareAndSet(false, true)) {
                killProcess()
                return@setDefaultUncaughtExceptionHandler
            }
            try {
                // A crash inside CrashActivity itself must not reopen it in a loop.
                if (isFromCrashActivity(throwable)) {
                    killProcess()
                    return@setDefaultUncaughtExceptionHandler
                }
                val source = "Uncaught exception on thread \"${thread.name}\""
                val report = buildReport(app, throwable, source)
                openCrashScreen(app, report)
            } catch (_: Throwable) {
                // Never let the handler itself throw: fall back to the platform handler.
                previous?.uncaughtException(thread, throwable)
            }
            killProcess()
        }

        // ANR-WatchDog watches the UI thread on its own thread; a freeze is routed into the same
        // funnel, so an ANR lands on CrashActivity with the thread dump and logcat in its report
        // instead of the system's "isn't responding" dialog.
        ANRWatchDog(ANR_TIMEOUT_MS)
            .setANRListener { error: ANRError ->
                handleFatal(app, error, "ANR (UI thread unresponsive)")
            }
            .start()
    }

    /**
     * Handles a fatal error from any source (uncaught exception, ANR watchdog). Same funnel as
     * the uncaught-exception path: one crash screen, then the process dies.
     */
    @JvmStatic
    fun handleFatal(app: Application, throwable: Throwable, source: String) {
        if (!handling.compareAndSet(false, true)) {
            killProcess()
            return
        }
        try {
            // A crash inside CrashActivity itself must not reopen it in a loop.
            if (isFromCrashActivity(throwable)) {
                killProcess()
                return
            }
            val report = buildReport(app, throwable, source)
            openCrashScreen(app, report)
        } catch (_: Throwable) {
            // Best effort: the process is already crashing.
        }
        killProcess()
    }

    private fun openCrashScreen(app: Application, report: String) {
        val intent = Intent(app, CrashActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra(CrashActivity.EXTRA_REPORT, report)
        }
        app.startActivity(intent)
        // Give system_server a beat to process the launch request before this process
        // dies; it then starts CrashActivity in a fresh process.
        SystemClock.sleep(150)
    }

    @Suppress("DEPRECATION")
    private fun buildReport(app: Application, throwable: Throwable, source: String): String {
        val stack = StringWriter().also { writer ->
            throwable.printStackTrace(PrintWriter(writer))
        }.toString()
        val trace = truncate(stack, MAX_REPORT_CHARS)
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val version = runCatching {
            val info = app.packageManager.getPackageInfo(app.packageName, 0)
            val code = PackageInfoCompat.getLongVersionCode(info)
            "${info.versionName ?: "?"} ($code)"
        }.getOrDefault("unknown")
        val logs = captureLogcat()
        return buildString {
            append("Time: ").append(time).append('\n')
            append("Version: ").append(version).append('\n')
            append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
            append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Source: ").append(source).append("\n\n")
            append(trace)
            if (logs.isNotBlank()) {
                append("\n\n--- logcat (last ").append(LOGCAT_LINES).append(" lines) ---\n")
                append(logs)
            }
        }
    }

    /**
     * Reads a recent logcat tail for this process. Runs on the crashing thread, so it must stay
     * small and never throw. Uses -d (dump & exit) to avoid blocking on a live stream.
     */
    private fun captureLogcat(): String {
        return runCatching {
            val pid = Process.myPid()
            val process = Runtime.getRuntime().exec(
                arrayOf("logcat", "-d", "-v", "threadtime", "--pid=$pid"),
            )
            val lines = ArrayList<String>(LOGCAT_LINES)
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    lines.add(line!!)
                    if (lines.size > LOGCAT_LINES) {
                        lines.removeAt(0)
                    }
                }
            }
            runCatching { process.errorStream.close() }
            runCatching { process.destroy() }
            truncate(lines.joinToString("\n"), MAX_REPORT_CHARS / 2)
        }.getOrDefault("")
    }

    private fun truncate(text: String, limit: Int): String {
        return if (text.length > limit) text.take(limit) + "\n… (truncated)" else text
    }

    private fun isFromCrashActivity(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            if (current.stackTrace.any { it.className == CrashActivity::class.java.name }) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun killProcess() {
        Process.killProcess(Process.myPid())
        exitProcess(10)
    }
}
