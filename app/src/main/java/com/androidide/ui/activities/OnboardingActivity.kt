package com.androidide.ui.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.androidide.R
import com.androidide.core.IdePreferences
import com.androidide.core.SdkManager
import com.androidide.ui.compose.AndroidIdeTheme
import com.androidide.ui.compose.OnboardingScreen
import com.androidide.util.TaskRunner
import com.itsaky.androidide.app.BaseApplication

/** Compose onboarding: 4 slides + Android SDK 30 android.jar download. */
class OnboardingActivity : ComponentActivity() {

    private var page by mutableIntStateOf(0)
    private var setupRunning by mutableStateOf(false)
    private var setupSucceeded by mutableStateOf(false)
    private var setupStatus by mutableStateOf("")
    private var setupPercent by mutableIntStateOf(0)
    private var retryLabel by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BaseApplication.setInstance(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (savedInstanceState == null) {
            setupStatus = getString(
                if (SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK))
                    R.string.setup_complete else R.string.setup_ready
            )
        } else {
            page = savedInstanceState.getInt(STATE_PAGE, 0)
            setupRunning = savedInstanceState.getBoolean(STATE_RUNNING, false)
            setupSucceeded = savedInstanceState.getBoolean(STATE_SUCCEEDED, false)
            retryLabel = savedInstanceState.getBoolean(STATE_RETRY, false)
            setupPercent = savedInstanceState.getInt(STATE_PERCENT, 0)
            setupStatus = savedInstanceState.getString(STATE_STATUS, setupStatus)
            if (setupRunning) {
                // The background task died with the old activity instance; let the user retry.
                setupRunning = false
                retryLabel = true
                setupStatus = getString(R.string.setup_ready)
            }
        }
        setContent {
            AndroidIdeTheme {
                OnboardingScreen(
                    page = page,
                    setupRunning = setupRunning,
                    setupSucceeded = setupSucceeded,
                    setupStatus = setupStatus,
                    setupPercent = setupPercent,
                    retryLabel = retryLabel,
                    onNext = ::onNext
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PAGE, page)
        outState.putBoolean(STATE_RUNNING, setupRunning)
        outState.putBoolean(STATE_SUCCEEDED, setupSucceeded)
        outState.putBoolean(STATE_RETRY, retryLabel)
        outState.putInt(STATE_PERCENT, setupPercent)
        outState.putString(STATE_STATUS, setupStatus)
    }

    private fun onNext() {
        when (page) {
            1 -> {
                requestPermissionsIfNeeded()
                page = 2
            }
            2 -> {
                if (setupSucceeded || SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK)) {
                    IdePreferences.setSetupComplete(true)
                    openMain()
                } else {
                    startSetup()
                }
            }
            3 -> {
                IdePreferences.setSetupComplete(true)
                openMain()
            }
            else -> page++
        }
    }

    private fun requestPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(permission), 42)
            }
        }
    }

    private fun startSetup() {
        setupRunning = true
        retryLabel = false
        setupStatus = getString(R.string.setup_downloading_sdk)
        TaskRunner.run({
            SdkManager.ensurePlatform(IdePreferences.DEFAULT_SDK) { message, percent ->
                TaskRunner.onMain {
                    setupStatus = message
                    setupPercent = percent
                }
            }
            true
        }, object : TaskRunner.ResultCallback<Boolean> {
            override fun onSuccess(result: Boolean) {
                setupRunning = false
                setupSucceeded = true
                setupStatus = getString(R.string.setup_complete)
                page = 3
            }

            override fun onError(error: Throwable) {
                setupRunning = false
                retryLabel = true
                setupStatus = getString(R.string.setup_failed,
                    error.message ?: error.toString())
                Toast.makeText(this@OnboardingActivity, setupStatus, Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private companion object {
        const val STATE_PAGE = "onboarding_page"
        const val STATE_RUNNING = "onboarding_running"
        const val STATE_SUCCEEDED = "onboarding_succeeded"
        const val STATE_RETRY = "onboarding_retry"
        const val STATE_PERCENT = "onboarding_percent"
        const val STATE_STATUS = "onboarding_status"
    }
}
