package com.androidide.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.widget.Toast
import com.androidide.R
import com.androidide.databinding.ActivityCrashBinding
import com.androidide.ui.activities.BaseIdeActivity
import com.androidide.ui.activities.MainActivity
import kotlin.system.exitProcess

/**
 * Crash screen opened by [CrashHandler]. Shows the report in a scrollable monospace text view,
 * with the same restart action in the toolbar and the footer, plus copy and exit.
 *
 * The UI is a plain XML layout ([R.layout.activity_crash]) on purpose: this activity is the last
 * resort for Compose composition errors, so it must not touch Compose or the crashed screen's state.
 */
class CrashActivity : BaseIdeActivity() {

    private lateinit var binding: ActivityCrashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCrashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val report = intent.getStringExtra(EXTRA_REPORT)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.crash_empty)
        binding.crashText.text = report

        binding.toolbarRestart.setOnClickListener { restartApp() }
        binding.footerCopy.setOnClickListener { copyReport(report) }
        binding.footerRestart.setOnClickListener { restartApp() }
        binding.footerExit.setOnClickListener { exitApp() }
    }

    private fun copyReport(report: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(
            ClipData.newPlainText(getString(R.string.crash_title), report),
        )
        Toast.makeText(this, R.string.crash_copied, Toast.LENGTH_SHORT).show()
    }

    /** Starts the launcher screen in a fresh task stack and leaves the crash screen behind. */
    private fun restartApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finish()
    }

    private fun exitApp() {
        finishAffinity()
        Process.killProcess(Process.myPid())
        exitProcess(0)
    }

    companion object {
        /** Extra with the formatted crash report, keyed by the receiver's full class name. */
        const val EXTRA_REPORT = "com.androidide.crash.CrashActivity.report"
    }
}
