package com.androidide.ui.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.androidide.R
import com.androidide.core.IdePreferences
import com.androidide.core.SdkManager
import com.androidide.databinding.ActivityOnboardingBinding
import com.androidide.ui.adapters.OnboardingSlideAdapter
import com.androidide.ui.adapters.OnboardingSlideState
import com.androidide.util.TaskRunner
import com.itsaky.androidide.app.BaseApplication

/** XML onboarding: 4 slides + Android SDK 30 android.jar download. */
class OnboardingActivity : BaseIdeActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var slides: OnboardingSlideAdapter

    private var page = 0
    private var setupRunning = false
    private var setupSucceeded = false
    private var setupStatus = ""
    private var setupPercent = 0f
    private var retryLabel = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BaseApplication.setInstance(this)

        if (savedInstanceState == null && shouldSkipOnboarding()) {
            IdePreferences.setSetupComplete(true)
            openMain()
            return
        }

        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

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
            setupPercent = savedInstanceState.getFloat(STATE_PERCENT, 0f)
            setupStatus = savedInstanceState.getString(STATE_STATUS, setupStatus)
            if (setupRunning) {
                // The background task died with the old activity instance; let the user retry.
                setupRunning = false
                retryLabel = true
                setupStatus = getString(R.string.setup_ready)
            }
        }

        slides = OnboardingSlideAdapter()
        binding.onboardingPager.adapter = slides
        binding.onboardingPager.setCurrentItem(page, false)
        binding.onboardingPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    page = position
                    render()
                }
            }
        )
        binding.onboardingNext.setOnClickListener { onNext() }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PAGE, page)
        outState.putBoolean(STATE_RUNNING, setupRunning)
        outState.putBoolean(STATE_SUCCEEDED, setupSucceeded)
        outState.putBoolean(STATE_RETRY, retryLabel)
        outState.putFloat(STATE_PERCENT, setupPercent)
        outState.putString(STATE_STATUS, setupStatus)
    }

    private fun render() {
        slides.state = OnboardingSlideState(setupStatus, setupPercent, setupRunning)
        val steps = listOf(R.id.step_0, R.id.step_1, R.id.step_2, R.id.step_3)
            .map { binding.root.findViewById<View>(it) }
        steps.forEachIndexed { index, step ->
            step.setBackgroundColor(
                ContextCompat.getColor(
                    this,
                    if (index == page) R.color.color_primary else R.color.divider
                )
            )
        }
        binding.onboardingNext.isEnabled = !setupRunning
        binding.onboardingNext.setText(
            when {
                page == 3 -> R.string.action_finish
                page == 2 && retryLabel && !setupSucceeded -> R.string.action_retry
                else -> R.string.action_continue
            }
        )
    }

    private fun onNext() {
        if (setupRunning) return
        when (page) {
            1 -> {
                requestPermissionsIfNeeded()
                setPage(2)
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
            else -> setPage(page + 1)
        }
    }

    private fun setPage(next: Int) {
        page = next
        binding.onboardingPager.setCurrentItem(next, true)
        render()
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
        render()
        TaskRunner.run({
            SdkManager.ensurePlatform(IdePreferences.DEFAULT_SDK, object : SdkManager.ProgressListener {
                override fun onProgress(message: String, percent: Int) {
                    TaskRunner.onMain {
                        setupStatus = message
                        setupPercent = percent.toFloat()
                        render()
                    }
                }

                override fun onDownloadProgress(downloadedBytes: Long, totalBytes: Long) {
                    if (totalBytes > 0) {
                        TaskRunner.onMain {
                            setupStatus = getString(
                                R.string.setup_progress_mb,
                                downloadedBytes / 1048576.0,
                                totalBytes / 1048576.0
                            )
                            setupPercent = (downloadedBytes * 80.0 / totalBytes).toFloat()
                            render()
                        }
                    }
                }
            })
            true
        }, object : TaskRunner.ResultCallback<Boolean> {
            override fun onSuccess(result: Boolean) {
                setupRunning = false
                setupSucceeded = true
                setupStatus = getString(R.string.setup_complete)
                IdePreferences.setSetupComplete(true)
                setPage(3)
            }

            override fun onError(error: Throwable) {
                setupRunning = false
                retryLabel = true
                setupStatus = getString(R.string.setup_failed,
                    error.message ?: error.toString())
                render()
                Toast.makeText(this@OnboardingActivity, setupStatus, Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun shouldSkipOnboarding(): Boolean =
        IdePreferences.isSetupComplete() ||
            SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK)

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
